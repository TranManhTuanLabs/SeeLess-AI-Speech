# Report: T2S v13.2.5 (Premium) — what it is, how it works, and the full feature inventory

- APK analyzed: `T2S-v13.2.5-Premium.apk` (14,415,415 bytes; sha256 `d28ab9d7ffaeed8f64a3b2f33c6be413b052c6fde3077364f18d6043eb4a441e`), downloaded from Google Drive (public link, no sign-in) on 2026-12-07
- Tools: `androguard` 4.1.4 (in a Python venv) + `unzip` + `strings` + `openssl` (no Java/apktool/jadx — the analysis VM has no Java). Static analysis only — the APK was **not installed or run**.
- Report date: 2026-12-07
- One-line conclusion: **T2S is a text-to-speech reader built around its own embedded WebView browser plus a file reader (TXT/PDF/EPUB). It reads web pages by injecting JavaScript into its own WebView to locate the tapped/selected word in the page DOM and extract the text from there to the end of the page — it does NOT use a TTS engine to find text, and it cannot read other apps' screens (no accessibility service). All speech goes through Android's standard `TextToSpeech` API with the user's installed TTS engine (Google TTS recommended); there is no built-in or cloud TTS engine of its own.**

---

## A. What this APK is, and how it works

### A.1. Identity (source: `AndroidManifest.xml`, `META-INF/CERT.RSA`)

| Item | Value |
|---|---|
| App name | **T2S** (full name on Play: "T2S: Text to Speech") |
| Package | `hesoft.T2S` (developer: HE SOFT, copyright © 2016–present) |
| Version | 13.2.5 (versionCode 1326) |
| Build date | 10 Sep 2023 (APK file dates; dex files dated 2023-09-10) |
| minSdk / targetSdk | 23 (Android 6.0) / **33 (Android 13)**; compileSdk 23 |
| Main activity | `hesoft.T2S.AppActivity` |
| Signature | Self-signed, C=IN only (no CN/OU/O), SHA1withRSA, valid 01 Nov 2020 → 26 Oct 2045; v1 (JAR) signature only (`META-INF/CERT.RSA`, `CERT.SF`) |
| Size / code | 3 dex files: `classes.dex` 2.34 MB, `classes2.dex` 8.71 MB, `classes3.dex` 8.8 KB; 17,694 classes total, of which **608 are the app's own** (`hesoft.*`); the rest are AndroidX, Play Services, Firebase, AdMob, Chromium/Pdfium support code |
| Native libs | arm64-v8a + armeabi-v7a only (11 `.so` per ABI): LAME MP3 encoder (`liblame.so`, `liblame-jni.so`), Pdfium (`libpdfium.cr.so`, `libpdfium-jni.so`) + Chromium support libs (`libabsl.cr.so`, `libicuuc.cr.so`, `libchrome_zlib.cr.so`, `libc++_chrome.cr.so`, `libpartition_alloc.cr.so`), `libc++_shared.so` |
| Permissions | Only 8: `INTERNET`, `ACCESS_NETWORK_STATE`, `SYSTEM_ALERT_WINDOW`, `WAKE_LOCK`, `FOREGROUND_SERVICE`, `POST_NOTIFICATIONS`, `READ_EXTERNAL_STORAGE` / `WRITE_EXTERNAL_STORAGE` (both maxSdkVersion 28) |
| UI languages | English, Vietnamese, Chinese (Simplified + Traditional) — string resources observed in all four; Vietnamese translation credited to "Orecahaha" |
| Resources layout anomaly | There is **no `res/` directory**. Compiled resources are stored under pseudo-directories named `classes.dex/`, `AndroidManifest.xml/` and `resources.arsc/` (e.g. `classes.dex/layout/browser.xml`). This is not a normal aapt build layout — see A.12 |

### A.2. The reading engine: Android system TTS only, one wrapper, no own engine

All speech goes through the standard Android `android.speech.tts.TextToSpeech` API. Evidence (dex cross-references via androguard):

- Exactly **one** call site for `TextToSpeech.speak` (`Ll/qj5;`), one for `synthesizeToFile` (`Ll/vm2;` — used by export-to-audio), one for `setVoice` (`Ll/yi5;`), one for `getVoices` (`Ll/gh5$c;`), two for `setSpeechRate` / `setPitch` (`Ll/zi5;` + one more), two for `setLanguage` (`Ll/kn6;`, `Ll/ph5;`), one for `setOnUtteranceProgressListener` (`Ll/zi5;`), one for `stop` (`Ll/gh5;`). The wrapper classes are R8-obfuscated (`l/*`), so their internal logic could not be read by name — but the call graph proves there is a single TTS funnel.
- `Voice.isNetworkConnectionRequired` is called (`Ll/bk5;`, `Ll/gh5$c;`) — this is how the app tells an **online (network) voice** from a **local voice** and warns/falls back when the network drops ("Online voice has high latency, and use network data. May stop working or switch to local voice when internet disconnected or server is busying").
- `TextToSpeech.isLanguageAvailable` is called (`Ll/kn6;`) to check voice/language support.
- `TextToSpeech.<init>` is called from two places (`Ll/cg5;`, `Ll/ph5;`).
- There is **no embedded TTS engine**: zero hits for eSpeak (the 63 "espeak" matches were the substring in "TypeSpeak"), zero for IVONA, zero for any cloud TTS host in dex strings, and no own TTS server URL. The "online voices" are voices exposed by whatever third-party TTS engine app the user installed (the UI string says: "%1$s is a third party speech engine app, it may require you to pay to use"). The recommended engine is Google TTS ("Google speech engine (Recommend)… completely free to use, support multiple languages and voices, can work offline, best compatibility with T2S"). An iFlytek engine settings activity (`com.iflytek.speechcloud.activity.SettingActivity`) is referenced, i.e. the app knows about at least one third-party engine.
- Word/sentence highlight sync uses `UtteranceProgressListener.onRangeStart` (1 hit in dex strings): the TTS engine reports the character range being spoken, and the app highlights it — in the browser via injected JS (see A.3), in files via its own text view.

### A.3. HEADLINE: how it reads aloud from a selected word to the end of a web page — embedded WebView + JS bridge (verdict)

**Verdict: embedded browser/WebView. The TTS engine never sees the page and never finds any text. T2S loads the page in its own WebView, injects JavaScript that labels every DOM node, and when the user double-taps a word or selects text, the JavaScript reports the exact DOM node + character offset back to native code through a `@JavascriptInterface` bridge. Native code then extracts the page text from that point to the end of the document and feeds it to the Android TTS engine segment by segment.**

Evidence, step by step:

1. **It is a real browser.** `hesoft.T2S.AppActivity` is aliased as `hesoft.T2S.BuiltInBrowser` with a `VIEW` + `BROWSABLE` intent-filter for `http`/`https` — T2S can register itself as a system browser. The browser module has tabs (`browser/model/Tab`, Room tables `TabEntity`, `TabSnapEntity`, `TabStateEntity`), bookmarks (`browser/bookmark/*`, Room `BookmarkEntity`), history (`browser/history/*`, `HistoryEntity`), address bar with suggestions, and a reader mode (`browser/module/reader/ReaderToolbarFragment`, layout `browser_reader_mode`). The app itself says: "The T2S's built-in browser is designed as a tool for reading web pages aloud, rather than a full-featured traditional browser."
2. **JavaScript is injected into every page.** Asset `assets/js_compiled/hesoft/T2S/js/browser/browser.js` (4,369 bytes, read in full) is injected into the WebView. `BrowserViewImpl` calls `WebView.addJavascriptInterface` (confirmed by xref) and `evaluateJavascript` (confirmed by xref, incl. `BrowserViewImpl$a`, `BrowserViewImpl$c`).
3. **The JS labels the whole DOM.** `browser.js` walks `document.body`, gives every element and every bare text node a unique id (`t2s0`, `t2s1`, …), wrapping bare text nodes in `<label>` elements so each one is addressable.
4. **Double-tap a word → speak from there.** `browser.js` installs `document.onclick = T2S.onClick`: a double-tap (two taps < 600 ms, < ~100 px apart) on a text node calls `document.caretRangeFromPoint(x, y)`, then `JSBridge.speak(elementId, word, offset)`. Clicks inside links (`<a>`) and inputs are ignored.
5. **Select text → speak from the selection.** `T2S.speakFromSelected()` takes `window.getSelection()`, takes the range's start container + start offset, and calls the same `JSBridge.speak(id, offset)`.
6. **The bridge is real native code.** `hesoft.T2S.browser.webview.BrowserViewImpl$JSBridge` exposes `@JavascriptInterface` methods `speak(String)`, `speak(String, String, int)`, `receiveHTML(String)`, `onNodeMissMarch()`, `internalEvent(String)`. (Same pattern for EPUB: `hesoft.T2S.file.epub.view.EpubWebViewController$JSBridge` with `speak(String, int)`, `receiveDisplayRang(...)`, `receiveTopElement(...)`, `onNodeMissMarch()`.)
7. **Full text extraction goes through the DOM.** `T2S.getHtml()` calls `JSBridge.receiveHTML(document.body.outerHTML)` — native code receives the entire page HTML and extracts the readable text from the tapped node to the end of the document. (Which parser native code uses could **not** be verified: there are **no Jsoup classes in the dex** — the `assets/OpenSourceLicense/JSoup.osl` file is only a license text, `Jsoup.parse` has zero callers — so the extraction is done some other way, likely regex/`android.text.Html` or a second JS pass. Marked unverified.)
8. **Highlight follows the spoken word.** `browser.js` function `hastv(startId, startOffset, endId, endOffset)` builds a DOM `Range` for the spoken segment, selects it, and smooth-scrolls it to the centre of the viewport (`Scroller.scrollToCenter`, `smoothScrollUp/Down` by one viewport). This is the visual highlight the user sees while listening, driven by the TTS `onRangeStart` callback. The setting "Highlight word instead of sentence in the built-in browser" switches the highlight unit from sentence to word.
9. **The `PROCESS_TEXT` selection menu is a different flow.** `TextMenuSpeakActivity` handles `android.intent.action.PROCESS_TEXT` (`text/plain`) — that is the "Speak" entry Android shows when the user selects text in *another* app. It receives the already-selected text from the OS and speaks it; it does not touch a web page. (See B.32.)

**What this means for the headline question:** if SeeLess wants "read from the selected word to the end of a web page", the T2S way requires the page to be open in *your own* WebView, with injected JS doing the locating. It cannot be done for an arbitrary page in Chrome/another app — T2S has no accessibility service and no notification-listener, so it has no way to see another app's page content. The TTS engine is only the voice at the end of the pipeline.

### A.4. How text gets into the app (all entry points)

| # | Entry point | Target | Notes |
|---|---|---|---|
| 1 | `PROCESS_TEXT` (`text/plain`) | `TextMenuSpeakActivity` (exported) | "Speak" in Android's text-selection menu in any app. The app warns that some apps (e.g. Chrome) truncate the text sent this way, and tells the user to use Copy/Share-to-speak instead ("T2S seems to have received an incomplete text"). `TextMenuSpeakWarningActivity` shows that warning |
| 2 | `ACTION_SEND` (`text/plain`) | `ShareSpeakActivity` (exported) | "Share-to-speak": share text from any app |
| 3 | `ACTION_SEND` (any file) | `ShareSpeakLoadFileActivity` | Share a file into T2S to open it |
| 4 | `ACTION_VIEW` (`content:` `text/plain`, `application/pdf`, `application/epub+zip`) | `LoadExternalFileActivity` (exported) | Open a file from another app / file manager |
| 5 | `ACTION_EDIT` (`text/plain`) | `LoadExternalFileActivity` | Edit a text file from another app |
| 6 | Clipboard monitoring ("Copy-to-speak") | `C2SService` (`:C2S` process) + `FSBService` + `ReadClipboardActivity` | `ClipboardManager.addPrimaryClipChangedListener` (1 caller, `Ll/y50;`). Copy text/URL in any app → floating speak button pops up; tap it to speak the clipboard. Android 10+ blocks background clipboard access, so the app works around it with a foreground `ReadClipboardActivity` (plus a `ReadClipboardActivityCompatibility` variant) and a "Speak copied text directly" mode |
| 7 | Paste a URL ("Load web page") | `file/module/webloader/LoadWebPageActivity` | Fetches a web page's text by URL and reads it |
| 8 | Type it | Type Speak mode (`typespeak/*`) | Type/paste text in the app and read it; auto-speak triggers on space / period / newline |
| 9 | Open a file inside the app | built-in file browser / system file browser (SAF), Recent Files | TXT / PDF / EPUB; "Open the most recent file" shortcut |
| 10 | System browser | `BuiltInBrowser` alias (`VIEW` + `BROWSABLE`, http/https) | T2S can be enabled as a system browser (opt-in; the app recommends *against* setting it as the daily default browser) |
| 11 | Launcher app shortcuts | `AppActivity` + `shortcuts.xml` | Long-press the launcher icon: Browser, File, Type Speak, Settings (actions `hesoft.T2S.action.browser/file/type_speak/settings`) |
| 12 | Quick Settings tiles | `SpeakClipboardTileService`, `C2SSwitchTileService` (both `:C2S` process) | Tile 1 speaks the clipboard immediately; tile 2 toggles Copy-to-speak on/off |
| 13 | Boot | `BootC2SReceiver` (`BOOT_COMPLETED`, `MY_PACKAGE_REPLACED`; `enabled=false` by default) | Restarts Copy-to-speak after reboot when the user enabled it |

**Not present:** no `BIND_ACCESSIBILITY_SERVICE` (cannot read other apps' screens), no notification-listener, no `QUERY_ALL_PACKAGES`, no Tasker/Locale plugin intents (zero hits for "tasker"), no home-screen widgets (no `AppWidgetProvider` anywhere; the layouts named `widget_*` are the floating control window, not launcher widgets), no `RECORD_AUDIO`, no camera, no contacts/location.

### A.5. File formats

- **Plain text / HTML** — read and edit (`file/text/*`, `file/simple/*`); `text/plain` via `content:` URIs.
- **PDF** — bundled Pdfium (`hesoft/android/pdf/pdfium/*`, `libpdfium.cr.so` + `libpdfium-jni.so`). Word-position tap with a yellow marker ("Text not found at the position you tapped, try aim at the yellow marker"; "If the yellow marker does not match the text position you actually see, it indicates this PDF file is incorrect"). Password-protected PDFs supported ("The PDF file require password"). Two-column "Rearrange text" fix. Explicitly **no OCR**: "Please note that T2S currently does not support recognizing text in images (such as scanned documents)".
- **EPUB** — Readium (`assets/readium/*`, `file/epub/*`, `EpubWebViewController` + `assets/js_compiled/hesoft/T2S/js/file/epub.js`, same JS-bridge pattern as the browser, with chapter navigation `ContentsNavSheetFragment`).
- **Web pages** — via the built-in browser or "Load web page by URL".
- **Audio export** — MP3 (LAME plugin) and WAV (see A.8).
- **Not supported:** no DOC/DOCX/MOBI/ODT/RTF (zero dex hits for those extensions except the substring ".doc" inside "document" in JS strings), no image OCR.

### A.6. Playback: the SpeakService pipeline

`hesoft.T2S.tts.service.SpeakService` is a foreground service (`foregroundServiceType` media playback, `0x00000002`) with `onStartCommand`/`onBind`/`onTaskRemoved`. It drives the single TTS wrapper, posts a media-style notification with playback controls (`MediaSession` is constructed once, caller `Ll/qe1;` — used for notification/media-button control), and applies the segmentation/text-processing pipeline before speaking. Playback controls found in strings/layouts: play/pause/stop, rewind ⏪ / forward ⏩ with configurable skip ranges (separate ranges in "Optimized mode"), repeat (repeat count), sleep timer, "Back to reading position", "Show speaking text" overlay (`ShowSpeakingActivity`), elapsed/estimated-remaining time, total character count. Audio focus: `requestAudioFocus` (1 hit); an option lets speech continue during a phone call instead of auto-pausing ("Note: When on, speech will not be automatically pause when you getting a phone call").

### A.7. Floating control window ("FSB" = floating speak button)

`SYSTEM_ALERT_WINDOW` permission + `copy2speak/fsb/FSBService` + `floatingcontrol/*` settings. A floating play button (layout `widget_floating_play_button`) appears over other apps; it can be configured (position, size, theme, which buttons show: rewind/forward/hide/settings), set to appear only when speech was started by another app, temporarily hidden by dragging it to a hide zone or tapping it again, and re-enabled from the notification ("You can re-enable the floating button form your notification screen"). The window requires the "display over other apps" permission and the app nags for it if missing. This is the closest analogue in T2S to SeeLess's Smart Bubble / Lite panel — but it is a *control* button, not a reading surface: the text itself is not shown in it.

### A.8. Export speech to audio

`TextToSpeech.synthesizeToFile` (caller `Ll/vm2;`) + the LAME MP3 encoder (native `liblame.so`, classes `hesoft/audio/lame/*`, plugin package `hesoft.t2s.plugin.encoder.mp3.lame` referenced in manifest `<queries>`). UI strings: "Export as audio file", "Exporting Audio…", "Export audio finished/failed", "MP3 format", "WAV format (Not recommended)", "Audio file bit rate:", "Merging Audio File". The MP3 encoder is a separate plug-in app installed from Play ("Use encoder plugin", "MP3 encoder plug-in initialization failed").

### A.9. Settings screens (every screen found)

Main `SettingsActivity` (with `SettingsActivityCompat` fallback UI and `SettingsActivityNoHistory` variant) plus: TTS settings (`tts/settings/*`, `TtsSettingsVMImpl`); text-process rules editor (`tts/settings/textprocess/*`); auto-sleep settings (`tts/settings/autosleep/*`, action `hesoft.T2S.tts.autosleep.settings`, opened via `MoreOptionsActivity`); floating-control settings (`floatingcontrol/*`: control + theme fragments); Copy-to-speak settings (`copy2speak/settings/*`, incl. repeat settings `C2sRepeatSettingsFragment`); theme settings (`settings/ThemeSettingsActivity`); compatibility settings (`settings/CompatibilitySettingsActivity`); background-compatibility settings (`tts/settings/compatibility/*`); "play with other audio" settings (`tts/settings/playwithother/*`); ad-preference settings (`ads/preference/ADPreferenceSettingsActivity`); About (`module/about/AboutActivity`); Help (`module/help/HelpWebActivity`, WebView); TTS-engine picker/install (`tts/getttsengine/GetTTSEngineActivity`); TTS error solutions (`tts/error/TTSErrorActivity`); purchase (`billing/purchase/PurchaseActivity`); debug room + log viewer (`debug/debugroom/DebugRoomActivity`, `debug/logger/ViewLogActivity`); notification-enable nudge (`settings/notification/*`); terms-of-service consent (`consent/TermsOfServiceConsentActivity`).

### A.10. Ads, billing, and the "Premium" question

- AdMob publisher `ca-app-pub-9064681363242992` (app id `admob-app-id-1780412863` in strings), 3 ad unit ids (`.../1834177662`, `.../1845835668`, `.../9024478060`); GDPR consent UI (`ads/*`, `ADPrivacyPolicyActivity`, personalized vs non-personalized ads).
- **Pro upgrade is a one-time Google Play purchase** ("* It's one-time payment"), via `billing/purchase/PurchaseActivity` + `ads/GoProFragment`; restore-purchase flow exists. Pro removes ads ("If you like this app and don't want to see ads, please consider buy the T2S: Pro upgrade").
- **This APK is a repack ("Premium" mod), not the pristine Play build.** Evidence: `lib/*/lib_LiteApks_Com.so` (the LiteAPKs repack marker) in both ABIs, and `classes3.dex` (8,816 bytes) containing `Larm/Loader;` — a loader stub typical of modded APKs. The signature is a self-signed C=IN cert, not a Play App Signing cert. Consequence: the "Premium" unlock in *this file* is almost certainly the mod's doing, not a purchase; feature behaviour observed here should still reflect the real app, but anything billing-related (what Pro gates, purchase flow) cannot be trusted from this file.

### A.11. What T2S does NOT do (checked, not assumed)

- No translation of text (zero real hits: "translate" = 0 in dex strings; "Translate" hits are `TranslateAnimation`; "deepl" hits are "deeplink"; "googleapis" hits are Firebase/Tink protobuf + AdMob). The only translation-adjacent feature is **"Translate Page (by Google)"**, which loads `https://translate.google.com/translate?sl=…` — i.e. it opens the Google Translate *proxy of the page* in the WebView; it does not translate text itself.
- No OCR / image text recognition (stated explicitly in a UI string, A.5).
- No screen reading of other apps (no accessibility service).
- No Tasker/automation intents, no home-screen widgets.
- No cloud TTS of its own, no own voice downloads (voice data lives in the engine app; "Manage voice data" deep-links into it).
- No dictionary/lookup feature.
- No shake gesture, no headset/Bluetooth remote control (zero hits; the "shake" hits are TLS "handshake"), no volume-key control.

### A.12. Repack / trust notes

- The resources-under-pseudo-directories layout (A.1), the LiteAPKs `.so` and the `Larm/Loader;` stub dex together say this file was unpacked, modified (Premium unlocked) and repacked by a third party. Static findings about *features* remain reliable (the mod only flips the Pro flag), but do not treat this file as the developer's release: do not sideload it, and do not copy its signature or billing behaviour.
- Code is R8-obfuscated: app class names are mostly kept, but method names are single letters, and the whole TTS wrapper lives in the obfuscated `l/*` package. So feature *existence* is proven by strings/manifest/class names, while internal algorithms (exact text-extraction walk, exact segment-chaining timing) are **unverified** — see the list at the end.

---

## B. Full feature inventory (the catalog for later porting)

Each item: what it does, then where it lives in the APK. Count: **75 features**. Items marked *(unverified detail)* mean the feature exists but the exact internal mechanism could not be read from the obfuscated code — see Appendix.

### B.1. Core reading

1. **Type-to-speak (type text, read it aloud).** Main mode: type or paste text into the app and play it. Two layouts: Classic mode and full-size mode. — `hesoft/T2S/typespeak/*` (layouts `type_speak.xml`, `type_speak_classics.xml`, `type_speak_classics_input.xml`, `type_speak_classics_log.xml`); `TypeSpeakControllerViewModel`, `TypeSpeakViewModelImpl`.
2. **Auto-speak while typing.** Reading starts automatically after the user types a space, a period or a newline (configurable trigger). Modes: "Auto speak: Off / Word / Sentence". — `hesoft/T2S/typespeak/fullsize/AutoSpeakOptionsFragment`; strings "The speech will start after entering a space or a period", "…after entering a period or a newline".
3. **Speech segmentation modes.** Text is split into speakable chunks by: Word, Sentence (short/simple sentence), Clause/compound sentence (long — the default), or Paragraph. Changing the mode warns it "may cause some speech engines latency increases". — `hesoft/T2S/tts/settings/*` (`TtsSettingsVMImpl`); strings "Speech segmentation", "Sentence (Default)", "Clause", "Paragraph", "Theo câu ghép (dài) (mặc định)" / "Theo câu đơn (ngắn)" / "Theo đoạn văn".
4. **Optimized mode (low-latency segment chaining).** A mode that reduces the pause between spoken segments and lets the user set separate skip ranges for rewind and forward. — strings "Optimized mode", "Optimized mode allows you to set the skip range of rewind and forward function separately"; `hesoft/T2S/tts/settings/*`.
5. **Speech rate control.** Slider for TTS rate. — `TextToSpeech.setSpeechRate` callers `Ll/zi5;`, `Ll/dj5;`; string "Speech rate".
6. **Speech pitch control.** Slider for TTS pitch. — `TextToSpeech.setPitch` callers `Ll/zi5;`, `Ll/cj5;`; string "Speech pitch".
7. **Voice selection.** Pick a voice from the current engine's voices (`TextToSpeech.getVoices`, caller `Ll/gh5$c;`; `setVoice`, caller `Ll/yi5;`). — strings "Speech voice", "Change voice", "Various voices".
8. **Favorite voice settings (voice presets).** Save the current engine + voice + language as a named favorite, view and remove favorites, and switch back to one later. — strings "Save as favorite voice settings", "View favorite voice settings", "Remove favorite voice settings".
9. **Language selection / voice language.** Choose the speaking language; the app checks availability with `TextToSpeech.isLanguageAvailable` (caller `Ll/kn6;`). — strings "Voice language", "Change language …".
10. **Online vs local voice handling.** Detects network voices via `Voice.isNetworkConnectionRequired` (callers `Ll/bk5;`, `Ll/gh5$c;`), warns that online voices have high latency, need network, and may stop or fall back to a local voice when the connection drops or the server is busy. — strings "Online", "* Online voice has high latency…", "The voice currently in use (-) is an online voice…".
11. **Word-level highlight (browser).** While reading a web page, highlight the word being spoken instead of the whole sentence (toggle). — string "Highlight word instead of sentence in the built-in browser"; JS `hastv()` in `assets/js_compiled/hesoft/T2S/js/browser/browser.js`; `UtteranceProgressListener.onRangeStart` (1 dex hit).
12. **Sentence highlight + auto-scroll (browser).** The spoken sentence is selected in the page DOM and smooth-scrolled to the centre of the viewport. — JS `hastv()` + `Scroller.scrollToCenter/smoothScrollUp/smoothScrollDown` in `browser.js`; `BrowserViewImpl$JSBridge`.
13. **Tap text to move the reading position.** Single tap on text in a file/browser view moves the speak cursor there. — strings "Single tap on the text to change the speaking position", "Nhấn một lần vào văn bản để thay đổi vị trí đọc"; `file/simple/internal/TextView`.
14. **Double-tap a word in a web page to speak from there.** Two taps < 600 ms on a word starts reading at that word and continues to the end of the page. — JS `T2S.onClick` (double-tap detector using `document.caretRangeFromPoint`) in `browser.js`; string "double-tap on the text to start speaking".
15. **Speak from the selected text in a web page.** Select text in the built-in browser → "Speak from here" reads from the selection start to the end of the page. — JS `T2S.speakFromSelected()` in `browser.js`; `JSBridge.speak(String, String, int)`; strings "Speak from here", "Speak selected text".
16. **Back to reading position.** Returns to the last spoken position after leaving/reopening (position persisted in Room: `TabStateEntity`, `TabSnapEntity`). — string "Back to reading position"; `hesoft/T2S/browser/data/room/*`.
17. **Pause / resume / stop.** Standard transport controls in the notification, floating window and in-app toolbars. — `TextToSpeech.stop` caller `Ll/gh5;`; layouts `widget_play_button.xml`, `type_speak_play_button.xml`, `menu/speak.xml`.
18. **Rewind / forward with configurable skip ranges.** Jump back/forward by N seconds (or N segments); in Optimized mode the rewind and forward ranges are set separately. — strings "Skip range of rewind ⏪", "Skip range of forward ⏩", "Rewind", "Forward", "Show rewind button", "Show forward button".
19. **Repeat.** Repeat the current text/segment a set number of times. — strings "Repeat", "Repeat times:"; `copy2speak/settings/C2sRepeatSettingsFragment` (repeat settings for Copy-to-speak).
20. **Auto sleep (sleep timer).** Stop speaking after a set time, or pause automatically after a period of inactivity ("Paused by Auto sleep", "T2S will turn off after %1$d minutes", "Will automatically pause after %1$d minutes"). — `hesoft/T2S/tts/settings/autosleep/AutoSleepSettingsVMImpl`; action `hesoft.T2S.tts.autosleep.settings`; strings `hesoft.T2S.AutoSleep.delay1/delay2`.
21. **Phone-call / audio-focus behaviour.** Speech auto-pauses on an incoming call by default; an option disables the auto-pause ("When on, speech will not be automatically pause when you getting a phone call"); a separate option allows playing together with other audio. — `requestAudioFocus` (1 dex hit); `hesoft/T2S/tts/settings/playwithother/AllowPlayWithOtherSettingsFragment`; string "Playing simultaneously".
22. **Keep speaking when the screen turns off.** Option to avoid speech pauses after the screen turns off (wake-lock behaviour). — strings "Avoid speech pauses after turning off the screen", "If speech pauses when screen is off and resumes when screen is on, turn this option on"; `WAKE_LOCK` permission.
23. **Text-processing rules (regex cleanup before speaking).** User-defined find/replace rules, with regex support (`\b` word boundaries) and a test area to try a rule. Pre-made rules include: remove [content in] square brackets, remove Wikipedia references, remove web links, remove unnecessary line breaks, replace a word (example: replace "△" with "triangle"). — `hesoft/T2S/tts/settings/textprocess/*` (`TextProcessSettingsActivity`, `TextProcessEditActivity`, `TextProcessSettingsVMImpl`, `TextProcessEditVMImpl`); Room entity `hesoft/tts/text/processor/userdefined/db/UserTextProcessorEntity`; strings "Custom rules", "Pre-made rules", "Regular expression", "Test area", "Remove [content from] square brackets", "Example: Replace \"△\" to \"triangle\"".
24. **Do-not-read filters.** Skip punctuation, Wikipedia references and web links while reading; avoid reading "tilde", "ellipsis", etc. — strings "Do not read aloud punctuations", "Do not read aloud references in wikipedia", "Do not read aloud web links", "Avoid read aloud \"tilde\", \"ellipsis\", etc.".
25. **Gray-area exclusion slider.** A slider defines a gray region (top/bottom margins) whose text is not read aloud. — string "Adjust the slider to change the gray area, text in the gray area will not be read aloud" *(unverified detail: which screens show the slider — most likely the file reader's margin/exclusion UI)*.
26. **Exclude page footer.** Option to skip page footers when reading files. — string "Exclude page footer".
27. **Rearrange text (two-column fix).** Reorders text top-to-bottom, left-to-right for two-column layouts; the app warns it can break reading order if the text is actually two columns. — string "Rearrange text" + "Arrangement will follow from top to bottom, left to right. If text is displayed in two columns, turning on it will break the text order instead".
28. **Character-limit handling + incomplete-text warning.** Detects when the OS/app truncated the text (Chrome's PROCESS_TEXT length limit) and warns the user ("T2S seems to have received an incomplete text", "Some apps (such as the Chrome browser) have text length limitations for sending to other apps via the text selection menu") and advises Copy/Share-to-speak instead; clipboard length limits are also noted. — strings as quoted; `TextMenuSpeakWarningActivity`.
29. **Show speaking text overlay.** A window/activity that displays the text currently being spoken. — `hesoft/T2S/ShowSpeakingActivity` (+ `ShowSpeakingActivity$VM`); strings "Show speaking text", "Speaking text".
30. **Elapsed / remaining time + character count.** Shows elapsed reading time, estimated time left, and total characters. — strings "Elapsed time:", "Estimated left time:", "Total characters: %1$d", "Depending on the speech rate".
31. **Type-speak history.** Past typed texts are kept in a Room database and listed in a log view. — `hesoft/T2S/db/typespeak/TypeSpeakHistoryEntity`; layouts `type_speak_classics_log.xml`, `text_search_dialog.xml`.

### B.2. Text entry paths

32. **Speak from Android's text-selection menu (PROCESS_TEXT).** "Speak" appears in the selection menu of any app; the selected text is spoken. — `hesoft/T2S/textmenuspeak/TextMenuSpeakActivity` (exported, intent-filter `PROCESS_TEXT` + `text/plain`); reads `Intent.EXTRA_PROCESS_TEXT` / `EXTRA_PROCESS_TEXT_READONLY`.
33. **Share-to-speak (ACTION_SEND text).** Share text from any app into T2S to speak it. — `hesoft/T2S/share2speak/ShareSpeakActivity` (exported, `ACTION_SEND` + `text/plain`).
34. **Share a file to open it.** Share a file from any app; T2S opens it in its reader. — `hesoft/T2S/share2speak/ShareSpeakLoadFileActivity`.
35. **Copy-to-speak (clipboard monitoring).** Copy text or a URL in any app → a floating speak button pops up; tap it to speak the clipboard. Includes a "Speak copied text directly" mode (no button, speaks immediately) and a "Reading the clipboard…" pop-up UI that auto-closes after a few seconds. — `hesoft/T2S/copy2speak/service/C2SService` (`:C2S` process), `ClipboardManager.addPrimaryClipChangedListener` (caller `Ll/y50;`), `C2SSettingsActivity`/`C2SSettingsVM`, strings "Copy-to-speak", "Copy-to-speak feature can pop up a floating speak button after you copy text or URL in other apps…".
36. **Android 10+ clipboard workaround.** Because Android 10+ blocks background clipboard access, Copy-to-speak falls back to a foreground activity to read the clipboard, with its own settings and explanations. — `hesoft/T2S/copy2speak/ReadClipboardActivity`, `ReadClipboardActivityCompatibility`, `ReadClipboardVM`; strings "Due to Android 10 and later operating system block clipboard access to all apps that run in the background, the Copy-to-speak feature has the following changes: …", "If Copy-to-speak often fails to read the clipboard, turn this option on".
37. **Open file from another app (VIEW/EDIT intents).** Opens `text/plain`, `application/pdf`, `application/epub+zip` via `content:` URIs; edits `text/plain`. — `hesoft/T2S/LoadExternalFileActivity` (exported; intent-filters in manifest).
38. **Load a web page by URL.** Paste a URL; T2S fetches the page text and reads it. — `hesoft/T2S/file/module/webloader/LoadWebPageActivity` (+ `LoadWebPageVM`); strings "Load web page content" / "Tải nội dung trang web", "Type URL".
39. **Built-in + system file browsers, recent files.** Open files from the built-in file browser (deprecated on Android 10+, the app recommends switching to the system SAF browser) or the system file picker; recent files list with swipe-to-delete and "Open the most recent file". — `hesoft/filepicker/FilePickerActivity`, `hesoft/T2S/file/recent/RecentFileActivity` (+ `RecentFilesVM`), `hesoft/T2S/db/file/FileEntity`; strings "Recent Files", "To remove a record, swipe it to right", "Built-in file explorer (Deprecated)".
40. **Text-file editing with save / save-as / link.** Edit an opened text file, save back to the original file ("After linking to the file (%1$s), the save operation will overwrite the original content"), save-as, auto-save option, reload-if-changed-externally prompt, internal backup restore if the file is deleted. — `hesoft/T2S/file/text/*` (`TextFileModel`, `TextEditVM`, `ConfirmChangeTextVm`), `file/module/*` dialogs; strings "Auto save", "Save file as", "This file has been modified by another app, do you want to reload it?", "The contents of the file have been restored by internal backup data".
41. **Create a new text file.** Blank file creation from inside the app. — strings "New file"; `hesoft/T2S/file/module/CreateTextFileDialogVM`.

### B.3. Built-in browser

42. **Built-in WebView browser with tabs.** Multi-tab browsing inside the app; tab state and snapshots persist in Room (`TabEntity`, `TabSnapEntity`, `TabStateEntity`). — `hesoft/T2S/browser/*` (`BrowserControllerModel`, `model/Tab`, `model/Tab$SpeakDataModel`); layouts `browser.xml`, `browser_tabs.xml`, `browser_tab_item.xml`; strings "Tabs", "New tab", "Open in new tab".
43. **Register as a system browser (optional).** T2S can handle `http`/`https` links system-wide; the app explicitly recommends *not* setting it as the daily default browser. — activity-alias `hesoft.T2S.BuiltInBrowser` (manifest); strings "Enable T2S's browser in the system", "We do not recommend you set it as the default browser for daily use…".
44. **Reader mode.** Strips a page down to article text with configurable font size, background color, border color, and "follow background color" theming. — `hesoft/T2S/browser/module/reader/ReaderToolbarFragment`; layout `browser_reader_mode.xml`; strings "Reader mode", "Font Size", "Background color", "Border color".
45. **Book reader mode.** A book-style reading layout for web pages. — string "Book reader mode".
46. **Translate page (by Google).** Opens the Google Translate proxy of the current page (`https://translate.google.com/translate?sl=…`) inside the WebView. This is *page* translation via Google's web service, not in-app text translation. — URL string in dex; strings "Translate Page (by Google)" / "Dịch Trang (bởi Google)".
47. **Find in page.** Searches within the loaded page (`WebView.findAllAsync`, caller `BrowserViewImpl`). — strings "Find in page", "Find", "{0,choice,0#Not found|1#1 match|1<{0} matches}".
48. **Search engines + address-bar search.** Search from the address bar with Google, Bing, DuckDuckGo or Startpage. — URL strings `https://www.google.com/search?q=`, `https://www.bing.com/search?q=`, `https://duckduckgo.com/?q=`, `https://www.startpage.com/search?q=`; `hesoft/T2S/browser/module/address/*` (AddressActivity/Fragment, SuggestFragment).
49. **Bookmarks (add / edit / import / export).** Bookmark manager with add/edit/delete, import and export. — `hesoft/T2S/browser/bookmark/*` (`BookmarkManagerActivity`, `BookmarksManagerVMImpl`, `BookmarkEditVMImpl`); strings "Add or delete bookmark", "Import bookmarks", "Export bookmarks".
50. **History + clear browsing data.** Per-visit history list; clear history, cookies, cached images/files. — `hesoft/T2S/browser/history/*` (`BrowserHistoryActivity`, `HistoryVMImpl`); strings "History", "Clear browsing data…", "Clear cookies", "Clear cached images and files".
51. **Full-screen mode.** Immersive reading ("Drag from top and touch the back button to exit full screen"). — string "Full screen mode" + the drag/back hint string.
52. **Downloads from web pages.** A download listener on the WebView. — `WebView.setDownloadListener` caller `Ll/gm8;`; string "Download" / "Touch to open the audio file".
53. **SSL / security warnings.** Custom SSL error page (`assets/browser/ssl_err.css`, local scheme `https://asset.browser.local/ssl_err.css`), certificate details, "Your connection is not private" warnings, option to proceed on an unsafe connection and re-enable warnings. — strings "Certificate details", "This server's security certificate cannot prove it is %1$s", "Re-enable security warnings"; manifest meta-data `android.webkit.WebView.EnableSafeBrowsing=true`.
54. **Link / image actions.** Long-press menu: copy link, copy link text, copy image link, share link, save image, open in new tab / in browser. — strings "Copy link", "Copy image link", "Save image", "Open in browser"; layout `browser_actions_context_menu_page.xml`.
55. **Home page with top sites.** Built-in start page with pinned top-site tiles and favicon fetching (letter fallback if no icon). — `assets/browser/home/home.html/.js/.css`, `assets/js_compiled/hesoft/T2S/js/browser/getFavicon.js`; string "Startpage".

### B.4. File reading (PDF / EPUB)

56. **PDF reading with word-position tap.** Tap a word in a PDF to start reading there; the tapped position is marked with a yellow marker, and the app warns when the PDF's own text layer is wrong. — `hesoft/T2S/file/pdf/*` (`PDFFileModel`), `hesoft/android/pdf/pdfium/*` (bundled Pdfium); strings "Text not found at the position you tapped, try aim at the yellow marker", "If the yellow marker does not match the text position you actually see, it indicates this PDF file is incorrect…", "This PDF file does not contain text", "This PDF file contains only a small amount of text".
57. **EPUB reading with the same JS-bridge technique as the browser.** EPUB chapters render in a WebView; the injected `epub.js` locates the tapped/selected word (by element path, not id) and reports display ranges back so reading position and highlight survive pagination. — `hesoft/T2S/file/epub/*` (`EpubFileVM`, `EpubWebView`, `EpubWebViewController` + `$JSBridge` with `receiveDisplayRang`, `receiveTopElement`, `speak(String, int)`); `assets/js_compiled/hesoft/T2S/js/file/epub.js`; `assets/readium/*` (Readium CSS/JS).

### B.5. Floating control, notification, system integration

58. **Floating control window (overlay play button).** A draggable floating button over other apps with play/pause/rewind/forward/hide/settings buttons; customizable (position, size, theme, which buttons show); can be set to appear only when speech was started by another app (Copy/Share-to-speak); hide temporarily by dragging it to a hide zone or tapping again; re-enable from the notification. — `SYSTEM_ALERT_WINDOW` permission; `hesoft/T2S/copy2speak/fsb/FSBService`; `hesoft/T2S/floatingcontrol/*` (`FloatingControlSettingsActivity`, `FloatingControlSettingsControlFragment`, `FloatingControlThemeSettingsFragment`, `RevealAnimationLayout`); layouts `widget_floating_play_button.xml`, `fc_settings.xml`, `c2s10_fsb_hide.xml`; strings "Floating-control-window", "Custom the Floating-control-window", "Drag to here to hide the floating button", "Temporarily hide the Floating-control-window", "Displaying the Floating-control-window only when the speech is started by other apps…".
59. **Notification playback controls + MediaSession.** Foreground-service notification with play/pause/rewind/forward/stop and a "Show speaking text" action; a `MediaSession` (constructed once, caller `Ll/qe1;`) exposes the session to the system. The app recommends enabling the notification and offers a compatibility toggle if it renders wrong on some devices. — `hesoft/T2S/tts/service/SpeakService`; `NotificationManager.createNotificationChannel` (7 callers); strings "Enable the notification to control playback in the notification bar", "Recommended to enable the notification", "Hide notification".
60. **Quick Settings tiles.** Two tiles: "Speak clipboard" (speaks the clipboard immediately) and a Copy-to-speak on/off switch. — `hesoft/T2S/copy2speak/qstile/SpeakClipboardTileService`, `C2SSwitchTileService` (both `:C2S`, `BIND_QUICK_SETTINGS_TILE`, `QS_TILE` intent-filter); strings "Speak clipboard content", "Copy-to-speak: ON/OFF".
61. **Start Copy-to-speak at boot (opt-in).** Receiver restarts the clipboard service after boot / app update when enabled (disabled by default). — `hesoft/T2S/copy2speak/service/BootC2SReceiver` (`BOOT_COMPLETED`, `MY_PACKAGE_REPLACED`, `enabled=false`).
62. **Launcher app shortcuts.** Long-press the launcher icon for Browser / File / Type Speak / Settings. — `AppActivity` meta-data `android.app.shortcuts` → `resources.arsc/xml/shortcuts.xml` (shortcuts `browser`, `file`, `settings`, `typespeak` → actions `hesoft.T2S.action.browser/file/settings/type_speak`); icons `ic_shortcut_browser_24dp`, `ic_shortcut_file_24dp`, `ic_shortcut_type_speak_24dp`, `ic_shortcut_settings_24dp`.

### B.6. Export, engines, settings, monetisation (items 63–75)

The inventory count above (62) covers B.1–B.5. The items below are further capabilities found in the APK, listed for completeness — **total cataloged features: 62 + 13 = 75**.

63. **Export speech to an audio file (MP3 / WAV).** Synthesizes the text to a file (`TextToSpeech.synthesizeToFile`, caller `Ll/vm2;`), encodes MP3 with the LAME plug-in, merges parts into one file; bit-rate selectable; WAV also offered ("not recommended"). — `hesoft/audio/lame/*` (`Native`, `a`, `b`), native `liblame.so` / `liblame-jni.so`; strings "Export as audio file", "Exporting Audio…", "Export audio finished/failed", "MP3 format", "WAV format (Not recommended)", "Audio file bit rate:", "Merging Audio File".
64. **MP3 encoder plug-in (separate app).** The MP3 encoder is an optional plug-in package (`hesoft.t2s.plugin.encoder.mp3.lame`, referenced in manifest `<queries>`); the app prompts to install it and reports plug-in init failures. — strings "Use encoder plugin", "MP3 encoder plug-in initialization failed", "MP3 encoder error".
65. **TTS-engine picker / installer / diagnostics.** Lists installed TTS engines, recommends Google TTS, deep-links to install a missing engine, shows engine info and error solutions (engine not responding, init failed, voice data missing, "The Speech Engine you are currently using contains several issues"). — `hesoft/T2S/tts/getttsengine/GetTTSEngineActivity`, `hesoft/T2S/tts/error/TTSErrorActivity`; strings "Install a speech engine to get started", "Install Google speech engine", "Show all speech engine options", "System default speech engine", "[%1$s] is not responding", "Speech engine time out", "Manage voice data".
66. **Voice-data management.** Opens the engine app's voice-data download screen and reports download status. — strings "Manage voice data", "You can check the download status of the voice data by tap Manage Voice Data in the settings", "Voice data is missing", "Before the voice (%1$s) data is downloaded, it may not work properly".
67. **Compatibility settings (OEM / background-kill workarounds).** A whole settings area for devices that kill background apps: battery-optimization guidance, "keep running" mode (with the system "app is running in the background" notice), links to dontkillmyapp.com, and toggles for notification/floating-window/UI rendering quirks per device. — `hesoft/T2S/settings/CompatibilitySettingsActivity`, `hesoft/T2S/tts/settings/compatibility/BackgroundCompatibilitySettingsVMImpl`, `hesoft/T2S/settings/SettingsActivityCompat`; strings "If the app frequently stops in the background, try changing the system battery settings…", "Visit dontkillmyapp.com for more information", "Keep running", "When on, the app will keep running in the background…".
68. **Theme settings.** Dark mode (follow system / prefer dark), theme color, toolbar/status-bar/navigation-bar colors and saturation, rounded-corner radius, text style (font). — `hesoft/T2S/settings/ThemeSettingsActivity`; strings "Dark mode", "Follow system", "Prefer dark mode", "Theme color", "Primary Color", "Status bar color saturation", "Radius of rounded corner", "Text style".
69. **In-app update via APK download.** If Play is unreachable, the app can download the latest APK itself. — strings "Download APK file", "If you unable download T2S from Google Play… you can download the APK file to get the latest version", "Get update on Google Play".
70. **Debug room + log viewer.** In-app debug log (record log, view log, share log file as an attachment) and a "debug room" screen for testing commands/rules. — `hesoft/T2S/debug/logger/ViewLogActivity`, `hesoft/T2S/debug/debugroom/DebugRoomActivity`; strings "View log", "Record log", "Share log file", "DebugRoom", "Hint: you can test the rule in the test area".
71. **Pro upgrade (one-time purchase) + restore.** Google Play Billing one-time purchase that removes ads; restore-purchase flow with troubleshooting steps (same Google account, open the app within 3 days of purchase or Play auto-cancels). — `hesoft/T2S/billing/purchase/PurchaseActivity`, `hesoft/T2S/ads/GoProFragment`; strings "Pro version upgrade", "Upgrade to T2S: Pro", "* It's one-time payment", "Restore purchase", "You've successfully upgraded to T2S: Pro". *(In this APK the Pro state is unlocked by the repack — see A.10.)*
72. **Ads + consent.** AdMob banners/interstitials (publisher `ca-app-pub-9064681363242992`; 3 ad units) with GDPR/UMP consent: personalized vs non-personalized ads, privacy-policy screen, "view the ad you saved when you were offline". — `hesoft/T2S/ads/*` (`BaseADFragment`, `GoProFragment`, `ADPreferenceSettingsActivity`), `hesoft/android/ads/consent/ui/ADPrivacyPolicyActivity`; strings "Ad Preferences", "Personalized Ad Experience", "Non personalized ADs", "Test Ad".
73. **Terms of Service + Privacy Policy consent on first run.** First-run consent screen; "By using T2S, you agree to the Privacy Policy and the Terms of Service." — `hesoft/T2S/consent/TermsOfServiceConsentActivity`; strings "Terms of Service", "Privacy Policy".
74. **Four-language UI.** English, Vietnamese, Chinese Simplified, Chinese Traditional string resources. — resource string pool (3,779 strings); "Thanks Orecahaha for providing Vietnamese translation".
75. **Google sign-in (purpose unverified).** "Sign in with Google" strings exist in all four languages, and `GoogleSignInAccount` appears in the dex — but `GoogleSignIn.getClient` / `getLastSignedInAccount` have **zero callers** in the app code, so what sign-in is for (if anything in this build) could not be established. Possibly leftover / Play Games / a removed feature. — *(unverified)*.

**Total cataloged: 75 features** (62 in B.1–B.5 + 13 in B.6).

---

## C. Recommendation — what is worth porting to SeeLess (and what is not)

Context for the ranking: SeeLess already has a Smart Bubble + Lite overlay that reads text selected in *other* apps (via `PROCESS_TEXT`/clipboard), a `WordPlayer` with word-level highlight, and an Android TTS path (`AndroidTtsSpeechProvider`). The question is what T2S does better or differently that is worth copying. Ranked by value ÷ effort for SeeLess:

### Port first (high value, small and self-contained)

1. **Text-processing rules (B.23 + B.24).** A small regex find/replace list applied to text before speaking (remove bracketed content, Wikipedia refs, URLs, line breaks, "read △ as triangle"), with a test area. This is a pure text function, no new permissions, and it directly improves TTS quality for the messy text SeeLess receives from other apps. Cheapest high-value port.
2. **Speech segmentation modes + Optimized mode (B.3 + B.4).** Word / sentence / clause / paragraph chunking with a low-latency chaining mode is exactly the problem SeeLess's `WordPlayer` already solves with a timer driver; T2S's "optimized mode" (less pause between segments, separate rewind/forward skip ranges) is a concrete design to compare against. Study first, port the settings, not necessarily the code.
3. **Auto-sleep + inactivity pause (B.20).** A sleep timer and "pause after N minutes of inactivity" are small, user-visible, and missing in SeeLess.
4. **Word highlight in the browser + scroll-to-centre (B.11 + B.12).** *If* SeeLess ever reads inside its own WebView (e.g. a "read this page" view), the whole `browser.js` pattern — label every DOM node with an id, `JSBridge.speak(id, offset)`, `hastv()` to select + scroll the spoken range into view — is directly reusable. Do not port it to the overlay: it only works inside your own WebView.
5. **Skip ranges for rewind/forward (B.18).** Configurable jump sizes (and separate rewind vs forward sizes in optimized mode) are a small settings + player change.
6. **Export speech to audio (B.63 + B.64).** `synthesizeToFile` + LAME MP3 encoding is a proven path; it is a bigger job (native LAME lib, plug-in or bundled encoder, file output UI) but it is a feature SeeLess does not have at all. Defer until the core reading is stable.
7. **"Back to reading position" (B.16).** Persisting the spoken position per source (T2S does it per browser tab in Room) is a small data change with real everyday value.

### Port with care (useful, but needs adaptation to SeeLess's architecture)

8. **Copy-to-speak + the Android 10+ clipboard workaround (B.35 + B.36).** SeeLess already reads the clipboard; T2S's lesson is the failure mode: background clipboard access is blocked from Android 10, so it falls back to a foreground activity (`ReadClipboardActivity`) and a "speak directly" mode, and it warns the user in plain language. Copy the *workaround and the wording*, not the floating button.
9. **Floating control window patterns (B.58).** The *behaviours* are worth copying, not the window itself: show the control only when speech was started by another app; drag-to-hide zone; tap-again-to-hide; re-enable from the notification. SeeLess's Lite panel already covers the "control" need — take the hide/re-enable gestures.
10. **Quick Settings tiles (B.60).** "Speak clipboard" and "Copy-to-speak on/off" tiles are cheap (two `TileService`s) and fit SeeLess's "read what's copied" flow well.
11. **PDF word-position tap (B.56).** Only if SeeLess adds PDF reading: Pdfium + yellow-marker tap-to-position is the reference design (and the honest warning that a wrong text layer makes the marker mismatch the visible text).
12. **Incomplete-text warning (B.28).** SeeLess receives truncated text from Chrome the same way T2S does. T2S's exact user-facing warning ("T2S seems to have received an incomplete text… use Copy-to-speak or Share-to-speak instead") is worth copying verbatim in spirit — it turns a silent failure into an actionable hint.

### Do not port

- **The built-in browser (B.42–B.55).** A whole browser (tabs, bookmarks, history, downloads, SSL UI) is a product of its own. SeeLess reads *other* apps' text; a browser would change what SeeLess is. The only browser pieces worth taking are the JS-bridge reading pattern (item 4 above) and the reader-mode text extraction idea.
- **EPUB reading (B.57)** — unless SeeLess decides to be a file reader; same for the file editor (B.40) and the built-in file browser (B.39).
- **Ads, billing, Pro upgrade (B.71 + B.72)** — monetisation, not reading; and this APK's Pro state is a mod artefact anyway.
- **Google sign-in (B.75)** — purpose unverified; do not copy an unexplained sign-in.
- **"Translate Page (by Google)" (B.46)** — it just opens Google's translate proxy; SeeLess can open the same URL without copying anything.

### The one architectural lesson

T2S's pipeline is: **entry point (share / selection / clipboard / file / browser) → plain text → text-process rules → segmentation → single TTS wrapper → highlight via `onRangeStart`**. Every entry point converges on the same pipeline, and the TTS engine is a replaceable detail at the end. SeeLess already has the same shape (entry points → `WordPlayer` → TTS provider); the gap is not architecture but the *edges*: text cleanup rules, segmentation options, sleep/repeat/skip controls, and honest handling of truncated or clipboard-blocked input. Port the edges first.

---

## Appendix: evidence index (to re-check any claim)

| Claim | Source in the APK |
|---|---|
| Name, package, version, SDKs | `AndroidManifest.xml`: `T2S`, `hesoft.T2S`, 13.2.5 (code 1326), minSdk 23, targetSdk 33 |
| Self-signed C=IN cert, SHA1withRSA, 2020–2045 | `META-INF/CERT.RSA` (openssl pkcs7) |
| 3 dex, 17,694 classes, 608 `hesoft.*` classes | androguard `AnalyzeAPK` class counts |
| Only 8 permissions | `AndroidManifest.xml` `<uses-permission>` list |
| `PROCESS_TEXT` → `TextMenuSpeakActivity`; `ACTION_SEND` → `ShareSpeakActivity`; `VIEW` pdf/epub/txt → `LoadExternalFileActivity` | `AndroidManifest.xml` intent-filters (read in full, 258 lines) |
| `BuiltInBrowser` alias, `VIEW`+`BROWSABLE` http/https | `AndroidManifest.xml` `<activity-alias>` |
| `SpeakService` foreground, media-playback type | `AndroidManifest.xml` (`foregroundServiceType="0x00000002"`) |
| `C2SService` (`:C2S`), `FSBService`, 2 QS tiles, `BootC2SReceiver` (disabled) | `AndroidManifest.xml` |
| JS bridge methods `receiveHTML` / `speak` / `onNodeMissMarch` | androguard method listing: `hesoft/T2S/browser/webview/BrowserViewImpl$JSBridge`, `hesoft/T2S/file/epub/view/EpubWebViewController$JSBridge` |
| DOM labelling, double-tap-to-speak, `speakFromSelected`, `getHtml`, `hastv`, smooth scroll | `assets/js_compiled/hesoft/T2S/js/browser/browser.js` (read in full, 4,369 bytes); same pattern in `assets/js_compiled/hesoft/T2S/js/file/epub.js` |
| Single `TextToSpeech.speak` call site; `synthesizeToFile`, `setVoice`, `getVoices`, `setLanguage`, `setSpeechRate`/`setPitch`, `setOnUtteranceProgressListener` callers | androguard dx xref (`Ll/qj5;`, `Ll/vm2;`, `Ll/yi5;`, `Ll/gh5$c;`, `Ll/kn6;`/`Ll/ph5;`, `Ll/zi5;`) |
| Online/local voice detection | `Voice.isNetworkConnectionRequired` callers `Ll/bk5;`, `Ll/gh5$c;` |
| `onRangeStart` highlight | 1 dex-string hit for `onRangeStart` |
| `addJavascriptInterface` / `evaluateJavascript` / `loadUrl` / `findAllAsync` callers | androguard dx xref (`BrowserViewImpl`, `EpubWebViewController`, `Ll/gm8;`, …) |
| No Jsoup in dex; `Jsoup.parse` 0 callers | dex class list grep (0 hits); `assets/OpenSourceLicense/JSoup.osl` is only a license file |
| No eSpeak / IVONA / DeepL / Google Translate API / Tasker / AppWidgetProvider / accessibility service | dex-string greps (the "espeak"/"deepl" hits were substrings: "TypeSpeak", "deeplink"); manifest component lists |
| Google Translate page proxy URL | dex string `https://translate.google.com/translate?sl=` |
| Search engines | dex strings `google.com/search?q=`, `bing.com/search?q=`, `duckduckgo.com/?q=`, `startpage.com/search?q=` |
| PDF via Pdfium; EPUB via Readium | classes `hesoft/android/pdf/pdfium/*`, `hesoft/T2S/file/pdf/*`, `hesoft/T2S/file/epub/*`; native `libpdfium.cr.so`, `libpdfium-jni.so`; assets `assets/readium/*` |
| MP3 export via LAME | classes `hesoft/audio/lame/*`; native `liblame.so`, `liblame-jni.so`; plugin package `hesoft.t2s.plugin.encoder.mp3.lame` in manifest `<queries>` |
| AdMob publisher + 3 units | dex strings `ca-app-pub-9064681363242992`, `.../1834177662`, `.../1845835668`, `.../9024478060`; app id `admob-app-id-1780412863` |
| LiteAPKs repack markers | `lib/arm64-v8a/lib_LiteApks_Com.so` + `lib/armeabi-v7a/lib_LiteApks_Com.so`; `classes3.dex` contains `Larm/Loader;` |
| UI strings (3,779 pool strings; EN/VI/ZH) | `resources.arsc` string pool via androguard `ARSCParser` |
| No `res/` dir; resources under `classes.dex/`, `AndroidManifest.xml/`, `resources.arsc/` pseudo-directories | `unzip -l` (1,470 entries, 30,989,828 bytes uncompressed) |
| App shortcuts: browser / file / settings / typespeak | `resources.arsc/xml/shortcuts.xml` (binary AXML, readable fragments) + `AppActivity` meta-data |
| MediaSession (1 caller), clipboard listener (1 caller), `requestAudioFocus` (1 hit) | androguard dx xref (`Ll/qe1;`, `Ll/y50;`) |
| `GoogleSignIn.getClient` / `getLastSignedInAccount` 0 callers | androguard dx xref |

### Not verified (do not treat as conclusions)

- The APK was not installed or run: nothing here is confirmed by live behaviour — no runtime check of the reading flow, the floating button, the notification, or whether the 2023 build still works on current Android.
- The exact native algorithm that turns a tapped DOM node id + offset into "text from here to end of page" (which parser, how it walks the DOM, how it handles iframes/frames, whether `receiveHTML` is used for that or only for reader mode). The JS side is verified; the native side is R8-obfuscated (`BrowserViewImpl` methods are single letters).
- Which screens show the "gray area" exclusion slider (B.25) and how the gray region maps to the text.
- What "Sign in with Google" (B.75) does, or whether it does anything in this build.
- What the `AndroidPillProxyActivity` (`hesoft/T2S/painintheass/*`) and the disabled `C2SFlgComponent` activity are for (names suggest Android-version workarounds; not traced).
- Whether the "Premium" unlock in this repacked file changes any feature gating relative to the real Play build (billing code paths were not traced).
- The exact skip-range defaults (seconds vs segments) for rewind/forward, and the exact auto-sleep delay options — only the existence of the settings is verified.
- Voice/language lists: these come from the installed TTS engine at runtime, so no fixed list can be extracted from the APK.
- Whether the built-in browser's "Translate Page (by Google)" still works (it depends on Google's translate proxy, which may have changed since 2023).
