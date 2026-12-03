package com.seeless.ai.speech.ui.read

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Log
import androidx.browser.customtabs.CustomTabsClient
import androidx.browser.customtabs.CustomTabsIntent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.seeless.ai.speech.AppFeaturePreferences
import com.seeless.ai.speech.SeeLessApp
import java.net.HttpURLConnection
import java.net.URI
import java.net.URL
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

// Dictionary lookup links, copied from the Mac repo's built-in defaults
// (TransPeek Sources/UI/PopupPanel/DictionaryLink.swift): the link
// structure already existed there, so Android copies it verbatim
// instead of inventing new URLs.
internal data class DictionaryLink(val name: String, val urlTemplate: String) {

    // URL for a selected text, or null when there is nothing to look
    // up (blank text, no placeholder, or a non-http(s) result).
    // {word} = first word, lowercased (dictionary paths are
    // case-sensitive); {text} = the whole trimmed selection.
    fun urlFor(text: String): String? {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return null
        val hasWord = urlTemplate.contains("{word}")
        val hasText = urlTemplate.contains("{text}")
        if (!hasWord && !hasText) return null
        var substituted = urlTemplate
        if (hasWord) {
            val firstWord = trimmed.split(Regex("\\s+")).firstOrNull() ?: return null
            substituted = substituted.replace(
                "{word}",
                percentEncodeDictionary(firstWord.lowercase(Locale.ROOT)),
            )
        }
        if (hasText) {
            substituted = substituted.replace("{text}", percentEncodeDictionary(trimmed))
        }
        val uri = runCatching { URI(substituted) }.getOrNull() ?: return null
        val scheme = uri.scheme?.lowercase(Locale.ROOT) ?: return null
        if (scheme != "http" && scheme != "https") return null
        if (uri.host.isNullOrEmpty()) return null
        return substituted
    }

    companion object {
        val defaults = listOf(
            DictionaryLink(
                "Oxford",
                "https://www.oxfordlearnersdictionaries.com/definition/english/{word}?q={word}",
            ),
            DictionaryLink(
                "Cambridge",
                "https://dictionary.cambridge.org/dictionary/english/{word}",
            ),
            DictionaryLink(
                "Google",
                "https://www.google.com/search?q={text}+meaning",
            ),
            DictionaryLink(
                "YouGlish",
                "https://youglish.com/pronounce/{text}/english",
            ),
            DictionaryLink(
                "Cambridge Vi",
                "https://dictionary.cambridge.org/dictionary/english-vietnamese/{word}",
            ),
        )
    }
}

// One stored string holds the whole customized list: a "v1" header
// line, then one link per line as name|urlTemplate. The header
// matters: a stored empty list (the user deleted every link) must not
// read back as "no customization" and silently restore the defaults.
private const val DICT_LINKS_VERSION_HEADER = "v1"

// Encode the effective list for storage (one field in preferences).
internal fun encodeDictionaryLinks(links: List<DictionaryLink>): String =
    (listOf(DICT_LINKS_VERSION_HEADER) + links.map { "${it.name}|${it.urlTemplate}" })
        .joinToString("\n")

// Decode a stored list, or null when there is no customization (null,
// blank, or a string from before this field existed). Malformed lines
// are skipped, so an older or hand-edited value cannot break the row.
internal fun decodeDictionaryLinks(encoded: String?): List<DictionaryLink>? {
    if (encoded.isNullOrBlank()) return null
    val lines = encoded.lines()
    if (lines.firstOrNull() != DICT_LINKS_VERSION_HEADER) return null
    return lines.drop(1).mapNotNull { line ->
        val sep = line.indexOf('|')
        if (sep <= 0) null
        else DictionaryLink(line.substring(0, sep), line.substring(sep + 1))
    }
}

// The links the row shows: the stored customization when one exists,
// otherwise the 5 built-in defaults.
internal fun effectiveDictionaryLinks(stored: String?): List<DictionaryLink> =
    decodeDictionaryLinks(stored) ?: DictionaryLink.defaults

// A custom link is addable only when the name survives storage (no
// blank, no separator/newline) and the template actually builds a URL
// (same guards as urlFor() — probed with a dummy word).
internal fun isValidCustomDictionaryLink(name: String, urlTemplate: String): Boolean {
    if (name.isBlank()) return false
    if (name.contains('|') || name.contains('\n') || name.contains('\r')) return false
    if (urlTemplate.isBlank()) return false
    return DictionaryLink(name, urlTemplate).urlFor("test") != null
}
// only RFC 3986 unreserved characters pass through; everything else
// (including spaces) is %XX-encoded, which is valid in path segments
// and query values alike. Stricter than Mac's version (which leaves
// non-ASCII letters to Foundation's URL parser): Android's URI has no
// such re-encoding, so non-ASCII is encoded here — the resulting URLs
// match Mac's tests (e.g. café → caf%C3%A9).
internal fun percentEncodeDictionary(value: String): String {
    val out = StringBuilder()
    for (char in value) {
        if (char in 'a'..'z' || char in 'A'..'Z' || char in '0'..'9' ||
            char == '-' || char == '.' || char == '_' || char == '~'
        ) {
            out.append(char)
        } else {
            for (byte in char.toString().toByteArray(Charsets.UTF_8)) {
                out.append("%" + "%02X".format(byte.toInt() and 0xFF))
            }
        }
    }
    return out.toString()
}

// Publisher host of the link template (Oxford/Cambridge/...), or null
// when the template has no host — the favicon is keyed by domain.
// Placeholders are swapped for a plain word first: a raw template is
// not a valid URI ({word} is illegal in a URI), so it must not be
// parsed as-is.
internal fun DictionaryLink.domain(): String? =
    runCatching {
        URI(urlTemplate.replace("{word}", "x").replace("{text}", "x")).host
    }.getOrNull()?.takeIf { it.isNotEmpty() }

// Favicon URL for a link (Mac DictionaryBarView loads one per link):
// Google's favicon service, keyed by the publisher DOMAIN only — the
// user's lookup text is never sent to the service.
internal fun DictionaryLink.faviconUrl(): String? =
    domain()?.let { "https://www.google.com/s2/favicons?domain_url=$it&sz=32" }

// In-memory favicon cache, keyed by publisher domain: one network
// fetch per domain per process (Cambridge + Cambridge Vi share a host,
// so one fetch serves both). Failures are remembered too, so a dead
// icon does not retry on every selection.
private val faviconCache = ConcurrentHashMap<String, ImageBitmap>()
private val faviconFailedDomains = ConcurrentHashMap.newKeySet<String>()

// Loads one link's favicon off the main thread, cached per domain.
// Null on any failure — the caller shows the first-letter tile.
internal suspend fun loadFaviconBitmap(link: DictionaryLink): ImageBitmap? {
    val domain = link.domain() ?: return null
    faviconCache[domain]?.let { return it }
    if (domain in faviconFailedDomains) return null
    val url = link.faviconUrl() ?: return null
    val bitmap = withContext(Dispatchers.IO) { fetchBitmap(url) }?.asImageBitmap()
    if (bitmap != null) faviconCache[domain] = bitmap else faviconFailedDomains += domain
    return bitmap
}

// One favicon download (5 s timeouts; non-200 or a bad image -> null).
// The network fetch is live-test only; the URL + fallback logic above
// is unit-tested.
private fun fetchBitmap(url: String): Bitmap? = runCatching {
    val connection = URL(url).openConnection() as HttpURLConnection
    try {
        connection.connectTimeout = 5000
        connection.readTimeout = 5000
        if (connection.responseCode != HttpURLConnection.HTTP_OK) return null
        BitmapFactory.decodeStream(connection.inputStream)
    } finally {
        connection.disconnect()
    }
}.getOrNull()

// Open a dictionary URL: a Chrome Custom Tab when a Custom Tabs-capable
// browser exists, otherwise the default browser (ACTION_VIEW). A Custom
// Tab opens as its own screen over SeeLess with a Back button back to
// the app — that is the "second panel" behaviour. WebView mode falls
// back to the browser until commit 2 wires the embedded screen.
// Live-test only: CustomTabsClient is an Android framework class.
internal fun openDictionaryLink(context: Context, url: String, openMode: String) {
    if (openMode != AppFeaturePreferences.DICT_WEBVIEW) {
        val packageName = runCatching {
            CustomTabsClient.getPackageName(context, null)
        }.getOrNull()
        if (packageName != null) {
            val opened = runCatching {
                CustomTabsIntent.Builder().build()
                    .apply { intent.setPackage(packageName) }
                    .launchUrl(context, Uri.parse(url))
            }.onFailure { Log.w(TAG, "Custom Tab failed: ${it.message}") }.isSuccess
            if (opened) return
        }
    }
    openUrl(context, url)
}

private const val TAG = "ReaderDictionary"

// One dictionary link's icon, Mac DictionaryBarView.linkIcon style:
// the 16dp favicon once loaded, else the first-letter tile (the tile
// shows immediately, so the row never waits on the network). Internal
// so the Settings list reuses the same icon + label as the row.
@Composable
internal fun DictionaryLinkIcon(link: DictionaryLink) {
    var favicon by remember(link) { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(link) {
        favicon = loadFaviconBitmap(link)
    }
    if (favicon != null) {
        Image(
            bitmap = favicon!!,
            contentDescription = null,
            modifier = Modifier
                .size(16.dp)
                .clip(RoundedCornerShape(3.dp)),
            contentScale = ContentScale.Fit,
        )
    } else {
        // First-letter tile (Mac fallback): initial in a faint rounded tile.
        Box(
            modifier = Modifier
                .size(16.dp)
                .background(
                    MaterialTheme.colorScheme.secondary.copy(alpha = 0.15f),
                    RoundedCornerShape(4.dp),
                ),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = link.name.take(1).uppercase(Locale.ROOT),
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.secondary,
            )
        }
    }
}

// Dictionary links row (Mac DictionaryBarView): one button per link,
// horizontal scroll; the caller shows it only when there is a selected
// word, and hides it while the celebration shows the share row.
@Composable
fun DictionaryLinksRow(
    lookupText: String,
    modifier: Modifier = Modifier,
) {
    // Context + open mode first, then the early return: the remember
    // count must be the same on every composition, hidden or shown.
    // The row shows the effective list: the stored customization when
    // one exists, otherwise the 5 built-in defaults.
    val context = LocalContext.current
    val prefs = (context.applicationContext as SeeLessApp).featurePreferences
    val openMode = prefs.dictionaryOpenMode
    val links = remember(lookupText) {
        effectiveDictionaryLinks(prefs.dictionaryLinksOverride).mapNotNull { link ->
            link.urlFor(lookupText)?.let { link to it }
        }
    }
    if (links.isEmpty()) return
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        // Tight gaps (Manh 2026-12-04): the links sat too far apart —
        // 4dp between buttons + 4dp side padding inside each button
        // (was 8dp + 8dp).
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        links.forEach { (link, url) ->
            // Short buttons (36dp, not the 48dp button default): the row
            // stays slim so the reading area keeps its space.
            TextButton(
                onClick = { openDictionaryLink(context, url, openMode) },
                modifier = Modifier.height(36.dp),
                contentPadding = PaddingValues(horizontal = 4.dp),
            ) {
                // Icon + label (Mac: 16dp icon, 4dp gap, link name).
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    DictionaryLinkIcon(link)
                    Text(
                        text = link.name,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.secondary,
                    )
                }
            }
        }
    }
}
