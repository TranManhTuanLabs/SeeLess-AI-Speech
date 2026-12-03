package com.seeless.ai.speech.ui.read

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.browser.customtabs.CustomTabsClient
import androidx.browser.customtabs.CustomTabsIntent
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.seeless.ai.speech.AppFeaturePreferences
import com.seeless.ai.speech.SeeLessApp
import java.net.URI
import java.util.Locale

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

// Percent-encode a substituted value (Mac DictionaryLink.percentEncode):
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
    val context = LocalContext.current
    val openMode = (context.applicationContext as SeeLessApp)
        .featurePreferences.dictionaryOpenMode
    val links = remember(lookupText) {
        DictionaryLink.defaults.mapNotNull { link ->
            link.urlFor(lookupText)?.let { link.name to it }
        }
    }
    if (links.isEmpty()) return
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        links.forEach { (name, url) ->
            TextButton(onClick = { openDictionaryLink(context, url, openMode) }) {
                Text(
                    text = name,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.secondary,
                )
            }
        }
    }
}
