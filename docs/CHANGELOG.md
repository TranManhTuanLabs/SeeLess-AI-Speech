## Unreleased — branch `feature/dictionary-custom-tab`

### Master plan v0.7 + T2S plan + OCR / Circle to Search rows (2026-12-09)

- **Docs (`241ec18b`):** `docs/MASTER_PLAN.md` updated to v0.7 with a "Status by feature" section — highlight, word-sync, OCR, TTS, auto-switch voice, RSVP, each with mac vs Android status.
- **Plan (`36b507eb`):** two T2S items added to `docs/TASK_QUEUE.md` — `FEAT-T2S-READ-FROM-WORD` (read from the selected word to the end of the page, in-app Full/Lite only) and `PLAN-T2S-PORT-LIST` (Manh re-tests the T2S app, then specifies which features to port from the 75-feature inventory).
- **Plan (`38323c7c`):** `FEAT-OCR-SCREEN` row extended — Xiaomi HyperOS 3 changelog says its Translate app does "continuous translation as you scroll" (second-hand; the Xiaomi APK could not be downloaded from any mirror). The live scroll & re-translate model is a Pro feature on TransPeek (flag-gated, one-time purchase); the frozen one-shot stays free. Shared design home: Mac repo `docs/RESEARCH/screenshot-capture/report.md` §7.
- **Plan (`b190f6e7`, `283b5ef7`):** `FEAT-CIRCLE-SEARCH` added — select a region → image search, on the SAME overlay screen as `FEAT-OCR-SCREEN` (not a separate feature). Android self-build: capture the region, send the image to Lens via `ACTION_SEND` (Lens accepts shared images); PC deferred (drag a square like OCR capture → new tab in the default browser). Open question (Manh to check live on the Xiaomi app): when the circled region contains text, does it capture the translated text or revert to the original?

### Three research reports (2026-12-07)

- **Research (`71bcafd0`):** three reports pushed to `docs/RESEARCH/` — dictionary APK report (Connect Cambridge Dictionaries v10.0: a WebView wrapper around Cambridge + JS scraping, no offline data, no API), T2S 75-feature inventory (conclusion: embedded WebView + JS bridge, not a TTS engine), autoswitch research (`onRangeStart` is engine-dependent; word highlight may be lost on some engines).
- **Docs (`1018d000`):** the dictionary APK report is trimmed to the APK + SeeLess menu material, with a pointer to the Mac repo doc for the TransPeek in-panel dictionary plan.

### Branch builds publish their own pre-release (2026-12-04)

- **Feature (Manh 2026-12-04):** a green `feature/**` build now publishes its own pre-release on the Releases page — tag `v<version>-<Build run>-branch` (e.g. `v0.9.12-151-branch`), asset `SeeLess-AI-Speech-<run>-branch.apk` — so a branch build is a direct download, no more digging into the Actions run page. The tag carries no branch name (Manh: "-branch is enough, looking at CI tells you which branch"). A later build deletes only older previews of THAT branch (filtered by the branch each release targets — `target_commitish`), never main's, never another branch's, never `-saved`. Same pattern as the Mac and Windows repos. First live proof: Build #151 attempt 2 GREEN published `v0.9.12-151-branch` (attempt 1 failed on a Maven Central 429 at "Build debug APK" — infra, not code; re-ran the failed jobs).
- **Change (Manh 2026-12-04):** workflow-only changes no longer trigger CI — `.github/workflows/**` is in `paths-ignore` (push + PR), same as the Mac repo. Editing a workflow file no longer burns a run; the next code push tests the new workflow.

### Tighter dictionary row, slimmer topbars, dictionary links in a card (2026-12-04)

- **Fix (Manh's live test on Build #148):** the dictionary links sat too far apart — the row used 8dp between buttons and each button kept the 8dp default side padding, so ~24dp sat between two link names. Now 4dp between buttons + 4dp side padding inside each button (~12dp between names). Button height stays 36dp.
- **Fix (Lite topbar, Manh 2026-12-04):** still too tall — the drag-handle top padding goes 4→2dp and the title row vertical padding 2→1dp, so the topbar goes 60→56dp. The 48dp icon buttons are untouched.
- **Fix (Full topbar, same numbers as Lite, Manh 2026-12-04):** the app top bar (shared by all tabs) goes slimmer — row vertical padding 4→2dp and the FREE PLAN pill vertical padding 6→4dp; the Read tab column top padding goes 8→4dp and the topbar-to-reading gap 12→8dp. Live-test: the top chrome takes less reading space on both surfaces.
- **Change (Settings dictionary links, Manh 2026-12-04):** the section no longer sprawls open across Settings — it is a card, collapsed by default ("Dictionary links (5)" + chevron), tap the header to expand. Each input has a description below it (Mac-style small text) instead of relying on the placeholder: name → "The name shown on the dictionary row."; link → "Use {word} for the selected word, {text} for the whole selection. Only http(s) addresses work." Live-test: Full → Settings → tap "Dictionary links" to expand, add a link and read the descriptions; Lite's Settings still shows no section.
- **Fix (Build #149 attempt 2, 2026-12-04):** the round-3 snapshot push overwrote the one-line `contentDescription` import that had fixed Build #147, so the build failed again at `ReaderSettingsPanel.kt:150` (`Unresolved reference 'contentDescription'`). The import is re-added (same single line); the round-3 changes themselves are untouched. Lesson: the local clone lags the remote after snapshot pushes — verify the import is present in the staged file before pushing a file that was fixed on the remote.

### Speech architecture recorded as the settled design (2026-12-04)

- **Architecture (Manh 2026-12-04):** the speech design is now written down as the app's architecture in `docs/ARCHITECTURE.md` §15.1 (mirrored in `docs/ARCHITECTURE-old-chatGPT-initial.md`): one `SpeechProvider` abstraction with many engines behind it (system Android TTS, Google engine, local, cloud), a `WordPlayer` with one shared word pointer and two drivers (WPM timer / TTS speech), and word-sync — the voice drives the highlight via Android `TextToSpeech.onRangeStart` → `RangeStart` → `currentWordIndex`. No code changed; the spec records what the code already does (ported from TransPeek-Windows `IWordPlayer`, following the Mac/SwiftRead direction). Auto-switch (per-word language segmenter) stays open research, scheduled 2026-12-07.
- **Deferred spec (Manh 2026-12-04):** OCR Screen Translate is recorded in `docs/TASK_QUEUE.md` (`FEAT-OCR-SCREEN`) and `docs/ARCHITECTURE.md` §19 + §33: tap it in the Smart Sidebar / expand menu → the app captures the screen itself, OCRs it, translates it, and overlays the translated text in place, replacing the original text on screen at its own position, like Google Lens screen translate. Spec only, no implementation yet.

### Customizable dictionary links, Full only (2026-12-04)
- **Feature (Manh 2026-12-04 01:47, revised spec):** Settings (Read tab only — Lite's Settings hides it) has a new "Dictionary links" section: every link, built-in or custom, can be DELETED, but none can be EDITED — a wrong link is deleted and re-added. Manh's reason: people learning a language other than English remove the English links they do not use. A custom link is added by name + URL template, using the same `{word}` (first word, lowercased) / `{text}` (whole selection) placeholders and RFC 3986 encoding as the built-ins (a blank name, a template with no placeholder, or a non-http(s) URL is rejected, with an inline error). A Reset button restores the 5 built-in defaults. Custom links appear in the dictionary row alongside the remaining built-ins, with favicon + first-letter fallback like the built-ins, and open via the same Custom Tab / WebView mode. The whole customization lives in one `AppFeaturePreferences` field (the encoded effective list — a `v1` header line + one `name|urlTemplate` line per link, so deleting every link stays empty instead of silently restoring the defaults); the row reads the effective list (defaults minus deleted plus customs) on every selection, and shows nothing when it is empty. Unit tests cover the encode/decode round trip, deleted built-ins staying deleted, delete-all staying empty, Reset restoring the 5 defaults, and the add guards. Live-test: in Full → Settings → "Dictionary links" → delete Cambridge, add "Wiktionary / https://en.wiktionary.org/wiki/{word}" → select a word → the row shows Wiktionary and no Cambridge; Reset brings all 5 back. Lite's Settings shows no such section.

### Slimmer dictionary row + tappable settings header (2026-12-04)
- **Fix (Manh's live test on Build #144, after the previous round):** the bottom bar is still too tall, and the gap from the top of the dictionary links to the reading area is too big. The dictionary buttons were 48dp tall (the Material button default) around a 16dp icon + label, so ~16dp of empty space sat above and below the link text on both surfaces. Each button is now 36dp, so the whole bottom-bar stack shrinks 12dp: Full 108→96dp (row 48→36 + 4dp gap + controls 56), Lite 104→92dp (row 48→36 + controls 56). The gap from the reading area to the link text shrinks with it: Full ~28→~22dp (12dp outer gap + ~10dp inside the button), Lite ~16→~10dp. The 12dp Full outer gap is shared with the topbar/content gaps, so it stays; `ReaderControls` is already at its floor (48dp buttons + 4dp padding) and is untouched. Live-test: select a word → the dictionary row is a slim strip right above the controls, with more room for the reading area.
- **Fix (Manh 2026-12-04 01:49):** the Settings header was 48dp tall and only the back icon was tappable. The whole header row is now the back button (arrow + "Reading settings" title, `Role.Button`, "Back to reading" semantics) rendered as a plain icon instead of an `IconButton`, so the header is 40dp. Shared component (`ReaderSettingsPanel`), so Lite and Full change together; nothing else in the settings panel changes. Live-test: open Settings → tap anywhere on the header row to go back.

### Slimmer topbar + tighter dictionary-to-controls gap (2026-12-04)
- **Fix (Manh's live test on Build #144: favicons show; topbar too tall, dictionary gap too big):** the Lite topbar chrome is slimmer — drag-handle top padding 8→4dp and topbar row vertical padding 4→2dp, so the chrome above the reading area goes 68→60dp; the 48dp icon buttons (touch targets) are unchanged. The Full topbar follows the same cut — outer Column top padding 12→8dp (topbar area 60→56dp); its bottom padding stays 12dp and all other gaps are untouched. The dictionary row now sits tight above the controls: Full bottom-bar `spacedBy` 12→4dp and shared `ReaderControls` vertical padding 8→4dp, so the visual gap goes 20→8dp in Full and 8→4dp in Lite. This supersedes the previous entry's "Spacing is unchanged (Full keeps the 12dp gap…)" — the 12dp gap is gone. Live-test: select a word → the dictionary row sits right above the control bar; the topbar takes less reading space.

### Dictionary row pinned to the bottom bar (2026-12-04)
- **Correction (Manh 2026-12-04 00:31):** the row he called "too high" was the DICTIONARY row, not the social share row — the share row was never moved (commit `11de6f08` only corrected a comment wording), so there is nothing to revert on the share row.
- **Fix:** the dictionary row is now grouped with `ReaderControls` in one bottom-bar block on both surfaces (Full `ReadScreen.kt`, Lite `LiteReaderPanel.kt`), so it renders directly above the controls and cannot sit up in the reading area. Investigation note: in Column order the row already sat directly above the controls on both surfaces, and its placement never changed since it was introduced (`9b1d2c6`) — the layout chain (Full: pager page → `Box fillMaxSize` → `Column fillMaxSize` with a `weight(1f)` content box; Lite: fixed 92% × 72% overlay window → `Surface fillMaxSize` → `Column fillMaxSize` with a `weight(1f)` content box) gives the row no path into the reading area. The pin makes the bottom-bar membership structural instead of relying on Column order alone. Spacing is unchanged (Full keeps the 12dp gap inside the block, Lite keeps the row flush above the controls), so the on-screen position is the same as before — now guaranteed by structure. Live-test: select a word → the dictionary row sits right above the control bar.

### INTERNET permission was missing, so favicons never loaded (2026-12-03)
- **Fix (Manh's live test: only letter tiles, no favicons):** the app manifest declared no `android.permission.INTERNET`, so the dictionary favicon loader (`HttpURLConnection` to Google's favicon service) failed on every fetch and every link fell back to the first-letter tile — the loader code and the URLs were correct. One line added to `AndroidManifest.xml`. INTERNET is a normal permission: declared in the manifest, granted automatically at install, no runtime prompt, no user action. Live-test: select a word → each dictionary button shows its real favicon instead of the letter tile.
- **Position check (corrected 2026-12-04):** Manh clarified the row he called "too high" was the DICTIONARY row, not the share row — the share row was never moved, so there is nothing to revert. The share row already sits directly above the controls on both surfaces — Lite's `CelebrationOverlay` column is bottom-anchored (`Alignment.BottomCenter`, since `a43e60c` "Lite congrats+share sit above control bar"); Full's `CompletionBlock` is placed in the `ReadScreen` column immediately before `ReaderControls`. No visual move in this commit. The stale "above the progress bar (Mac §14.5)" wording is corrected in the code comment + READER_SPEC F8 — there is no persistent progress bar on Android (the only progress indicator is the scrubbing bar inside the controls row, shown only while scrubbing). The dictionary row is pinned to the bottom bar in its own commit (see the entry above).

### Dictionary links show favicon + label (2026-12-03)
- **Polish (Manh: "Cho đẹp"):** each dictionary button now shows the publisher's favicon (16dp, rounded corners) before the link name, Mac `DictionaryBarView` style — favicon loads async from Google's favicon service keyed by publisher domain only (the lookup text is never sent); while it loads (or when the fetch fails) the button shows the first letter of the name in a faint rounded tile. No new dependency: the fetch is a hand-rolled `HttpURLConnection` + `BitmapFactory` loader with an in-memory per-domain cache (Cambridge + Cambridge Vi share a host, so one fetch serves both). The text label is unchanged. URL building + fallback logic has unit tests; the actual network fetch is live-test only.

### Dictionary links open in Custom Tab (2026-12-03)
- **Feature (Manh's decision, try both paths):** a dictionary links row (Oxford, Cambridge, Google, YouGlish, Cambridge Vi) appears when the user selects text, in both Full (Read tab) and Lite (panel), directly above the controls (part of the bottom bar). Lookup word = the user's selected word (drag selection first, else the tapped word); a multi-word selection looks up its first word. The row hides while the celebration shows the social share row, so the two never overlap. The links are copied verbatim from the Mac repo's built-in defaults (`TransPeek Sources/UI/PopupPanel/DictionaryLink.swift` — Manh: the structure already existed there, just copy it over), including the `{word}` (first word, lowercased) / `{text}` (whole selection) templates and RFC 3986 percent-encoding. Tapping a link opens a Chrome Custom Tab (`androidx.browser:browser:1.8.0`, `CustomTabsIntent.launchUrl`, pinned to a Custom Tabs-capable browser via `CustomTabsClient.getPackageName`); when no such browser exists it falls back to the default browser (ACTION_VIEW). (Build #132 failed on 1.10.0: it needs compileSdk 36 + AGP 8.9.1, app is on 35 / 8.7.2 — 1.9.0 needs 36 too, so 1.8.0 is the newest that fits; the Custom Tabs APIs used here exist since 1.0.) Settings has a "Mở từ điển bằng" chooser (Custom Tab / WebView, persisted in `AppFeaturePreferences`, default Custom Tab) — **choosing WebView still opens the browser in this commit; the embedded WebView screen arrives in a separate commit 2 (own commit, easy to revert).** URL building has unit tests (one per publisher, incl. multi-word → first word, café → caf%C3%A9); opening a Custom Tab is live-test only.

### Baseline: Build #131 (2026-12-03)
- **Decision (Manh):** the Build #131 state is the NEW stable baseline (branch `feature/lite-overlay-improvements` at `a6303537` + docs `b6bd8a49`; supersedes the 2026-12-02 baseline main `a92b9d5` / build 62). Status: Build #131 GREEN (run 47044751590); `-saved` `v0.9.12-131-saved` published — live test pending.
- **Rules (Manh):** every new feature on top of the baseline is recorded in full in the docs in the same round; later work (dictionary, WebView, …) goes on a NEW branch off the baseline.

### Spec: Translate hide/show limitation + panel UI frozen (2026-12-03)
- **Spec (Manh):** READER_SPEC, FAST_READ, ARCHITECTURE (both files) and PROJECT_STATE now record WHY the panel must hide on Translate and return by timer: the Lite overlay sits above normal windows while the Translate popup is a dialog-themed normal Activity that opens under it; no close signal exists, so the 6 s timer + bubble tap is the only return path (6 s is a heuristic, not a guarantee).
- **Decision (Manh):** panel UI is FROZEN as it is now (Build #131 state) — update it again only when a new feature is added.

### Timers 5 s → 6 s (2026-12-03)
- **Change (Manh):** both 5 s timers go to **6 s** — the Translate re-show delay (`RE_SHOW_DELAY_MS`, Lite comes back after translating) and the Lite celebration exit delay (panel stays after finishing so Share is tappable). The confetti burst itself stays ~3 s.

### Celebration: turmeric congratulations + Lite stays 5 s (2026-12-03)
- **Fix (Manh's live test):** Lite hid ~3 s after finishing — too fast to tap Share. The panel now stays **5 s** (confetti burst is still ~3 s; the congratulations + share row stay 2 s longer). **Colors:** the congratulations line is now a **turmeric fill (`#D97706`) with white text on both surfaces** (Lite: was dark pill + yellow text; Full: was plain onSurface text with no background — now the same turmeric pill, to try on device).

### Re-show delay 3 s → 5 s (2026-12-03)
- **Fix (Manh's live test):** with the 3 s timer the panel came back while the Google Translate popup was still open — translating a second word then sent the new text to a popup already holding the old text, and it did not take the new word. The delay is now **5 s**, so the user closes Translate first and the panel comes back just in time. If he stays in Translate longer than 5 s, the panel still returns while it is open (timer only, no close detection — the trampoline route was already rejected). Supersedes the 3 s in the "Hide Lite panel" section below.

### Version advances per build (2026-12-03)
- **Fix (Manh's live test):** at install time the app still showed the old version — `versionCode` (40) and `versionName` ("0.9.12-FreePlan-Stable-Release-OK") were static, so every CI build looked like the same version to the installer and app info. Now one CI build = one newer version: `versionCode` is the GitHub run number (127, 128, … — only grows, so upgrades always apply) and `versionName` is "0.9.12 (Build N)" — the same string the app already shows in Settings/Home. Local builds stay versionCode 40 / "0.9.12 (Build local)". The in-app display logic is unchanged (`SHORT_VERSION` is still "0.9.12" from the base name).
- **PR-time note (do not lose):** main's workflow step "Read short version" greps `versionName =` for a quoted X.Y.Z — the `versionName` line is computed now, so when this branch syncs/merges to main that step must grep `appVersionName` instead, or its guard fails and no pre-release publishes.

### Lite in-app button opens Read tab (2026-12-03)
- **Correction (Manh's live test on Build #124):** he had asked for the Speak tab at 10:43 but meant **Read** — from the Lite reading panel the natural destination is the Read tab, not Speak. The Lite topbar in-app button now opens the main app straight to the **Read** tab (`extra_open_tab=read`, pager index 1); `TAB_SPEAK` is gone (was only used by this button) and "speak" is now an unknown name (ignored, never crashes the open). The bubble menu's open-app row stays plain (no tab). The actual tab switch on device is live-test only.

### Hide Lite panel on Translate, auto re-show after 3 s (2026-12-03)
- **Revert (Manh's live test on Build #123):** keeping the Lite panel visible while translating FAILED on device — the Translate popup is a normal app-window activity, so the overlay panel covers it. Translate hides the Lite panel again (reverses ff8dcdb; the `onHideLitePanel` plumbing is restored in the toolbar, Lite wiring, and Full no-op). The hide is improved over the old 05:08 behavior: it only **pauses** (never stops), so the position is kept.
- **Return (Manh's choice: both timer + bubble):** after the hide, the panel comes back by itself after **3 s** at the same word, still paused — Play resumes from there (no auto-play). The timer is cancelled when a bubble tap, a full hide, or the main app opens; at fire time it only re-shows when the paused passage is still current (a load counter captured at hide time). Bubble tap keeps its existing behavior (reads the current clipboard, so new text wins naturally) plus one rule scoped to the hide episode: the same text resumes the paused panel instead of reloading from word 0. The on-device behavior (popup visible, panel back after 3 s at the same word, bubble resume) is live-test only.

### Select All in Full + Lite in-app button opens Speak tab (2026-12-03)
- **Change (Manh's live-test feedback on Build #123):** Select All is now in the Full menu too (was Lite only) — the same row (Translate, Copy, Select All, ⋮) on both surfaces; the `ReaderMenuVariant` split is gone (the host no longer takes a variant). Full's toolbar already had `getFullText` wired and both surfaces share `ReaderContent`'s `WordSelectableText`, so the whole-passage highlight works in Full with no extra plumbing. The highlight part is live-test only (unit tests cover the toolbar text only).
- **Change:** the Lite topbar in-app button now opens the main app straight to the **Speak** tab (was: brings the app to front on the Home tab). The open intent carries an `extra_open_tab` extra ("speak"); `MainActivity` forwards it to a `requestedTabIndex` flow in `SeeLessApp`, and the root pager scrolls to it (handled in `onCreate` and `onNewIntent`, so it works whether the app was closed or already open). Bubble menu + launcher opens are unchanged (no extra).

### Icon-only selection menu with Select All (2026-12-03)
- **Change (Manh's decision):** the selection menu row is icons only,
  no text labels, on both surfaces. Lite gains Select All + ⋮ (was
  Translate + Copy icons only); Full drops the "Translate"/"Copy" text
  labels (was icon + text buttons). The ⋮ dropdown keeps icon + text
  (Share, Search the web) in both, now one shared `MenuOverflow`
  composable — no duplicate.
- **Feature:** Select All (Lite only) selects the whole passage in one
  tap: the toolbar takes the full text (words joined, plumbed from the
  ViewModel) and raises a counter the reader content watches to
  highlight the passage (each mounted text highlights its own span, so
  Basic 2 lines cover it together). Translate/Copy/Share/Search then
  use the full text via the existing resolve path. Reverses the
  2026-12-03 00:00 "no Select All anywhere" call — with own-selection
  there are no system handles, so dragging a long passage was the only
  way to grab it all. The highlight part is live-test only (unit tests
  cover the toolbar text only).

### Lite panel stays visible while translating (2026-12-03)
- **Change (Manh's decision, reverses 2026-12-03 05:08):** tapping
  Translate no longer hides the Lite panel — the panel stays visible
  while Google Translate's popup is open, so closing the popup returns
  to the reading position instead of restarting from word 0 (the hide
  reset to word 0, which broke the reading flow). The reader still
  pauses before the popup opens (no voice under it); Play resumes from
  the same word. The `onHideLitePanel` plumbing is removed (toolbar,
  Lite + Full wiring, tests). Live test must confirm whether the
  dialog-style PROCESS_TEXT popup is covered by the overlay panel —
  if it is, this reverses again (option B: hide but remember the
  position).

### Own text selection (round C, 2026-12-03)
- **Fix:** the drag-select Copy/Translate path failed 18/18 on device
  (Build #115: 12/12, Build #117: 6/6) — the copy-readback found
  nothing while the menu stayed up. Round-B logging disproved the
  dispose theory: the Text never left composition in any failing
  window (zero `WordSelectableText disposed` between menu-show and a
  failed tap), so the death is not observable or fixable from our
  side. The reader now owns selection: long-press + drag is tracked
  in `WordSelectableText` (word-snapped via `TextLayoutResult`, the
  text is captured while the selection is alive, highlight drawn per
  line), and the menu uses the captured text — no `SelectionContainer`,
  no clipboard readback. Copy writes the captured text straight to
  the clipboard (user intent only). A drag that starts after the
  long-press timeout is a selection; an immediate drag is still a
  scrub (the gesture loop checks the selection flag). Basic 2: a drag
  cannot cross lines (each line is its own text). Pure offset/word
  math has unit tests (`ReaderSelectionTest`); the gesture + menu
  behavior is live-test only.
- **Removed:** the temporary `SeeLessSelect` diagnostic logs (the
  diagnosis landed — see below).

### Pause when the selection menu opens (2026-12-03)
- **Fix:** every successful lookup played the voice along with it —
  the tap before the long-press seeks while playing, so the voice
  kept speaking under the menu. The menu now pauses the reader the
  moment it appears (Lite + Full; pause keeps the position, Play
  resumes from the selected spot). A scrub that ends while the menu
  is showing also stays paused instead of resuming under it.

### Diagnostic logging for the drag-select race (2026-12-03, temporary)
- **Temporary, remove after diagnosis:** `Log.d` lines under one tag
  `SeeLessSelect` (Termux: `logcat -s SeeLessSelect`) at the exact
  points that decide a Copy/Translate tap — menu shown (copy callback
  present?), Copy tap (menu state?), `resolveText` (tapped word vs
  copy-readback, clipboard length), Translate tap (resolved text,
  panel opened?), and scrub start/end (was playing? word index).
  The logs go through `runCatching` so unit tests (JVM, where
  `Log.d` throws) never fail on a log line. Live test showed two
  paths: voice + clipboard change = the copy-readback found the
  selection; no voice + no clipboard change + panel still opens =
  the stale tapped word fired instead. The log will show which
  branch each attempt takes.
- **Round B (2026-12-03):** two more points — `WordSelectableText`
  dispose (the selectable Text leaving composition) and `isPlaying`
  flips (playing↔paused view switches). Live test on Build #115
  showed the copy path failing 12/12 while the tapped-word path
  worked 3/3: the selection is dead at tap time while the menu stays
  visible, which matches Compose's `afterSelectableUnsubscribe`
  path (unsubscribe orphans the subselection; the toolbar update
  returns early without hiding). These logs pin down what unsubscribes
  the Text between menu-show and tap.
- **Round C (2026-12-03):** the logs are removed — the diagnosis
  landed (dispose disproved: zero dispose lines in any of the 6
  failing windows on Build #117; the 3 dispose lines in that batch
  all came after successful tapped-word taps, at Translate time) and
  the selection mechanism was replaced (own selection, no
  `SelectionContainer`, no clipboard readback).

### Translate: keep clipboard + silence reader (2026-12-03)
- **Fix:** translating a selected word replaced the user's clipboard
  with that word (the menu reads a drag selection via copy + read
  back) — the clipboard is now saved and restored around it, so
  reopening Lite via the bubble shows the original long text again.
  Not Google: Translate gets the text via EXTRA_PROCESS_TEXT, no
  clipboard involved (live test).
- **Fix:** the reader kept speaking while the Translate panel opened
  (stop ran after the intent) — it now pauses/stops before the
  panel opens, Lite and Full (live test).
- **Lite celebration:** congratulations line now sits on a dark pill
  with yellow text, so it no longer blends with the focus/around
  text behind the confetti.

### Overlay permission deep link on Xiaomi (2026-12-03)
- **Reverted the same day:** the Xiaomi app-info detour (Build #112)
  is gone — app info still needs permission → other permission →
  display pop-up windows → always allow, and OEM menu paths differ
  by manufacturer, so the direct overlay page (`package:` URI) is
  back for all phones, Xiaomi included.

### Celebration layout + dark theme (2026-12-03)
- **Fix:** Lite celebration sat in the middle of the panel — the
  congratulations line + share row now sit at the bottom, right above
  the control bar.
- **Fix:** Full congratulations line was black in the dark theme (no
  `Surface` ancestor on the Read screen, so the ambient content color
  stayed black) — the line now uses `onSurface` explicitly, same in
  Lite for safety.

### Contact email (2026-12-03)
- **Change:** developer contact email `tuantran93hb@gmail.com` →
  `tuanmanhtran.vn@gmail.com` (Home Developer card + Settings About &
  Support mail links — all three read the one `DEVELOPER_EMAIL` const).

### Lite overlay improvements (2026-12-01)
- **Fix:** Lite overlay was silent — it kept the empty startup speech
  provider (`SpeechProviderSpeaker` captured the instance at app start;
  `bindLiveProvider` never updated it), so Lite spoke through an empty
  resolver and fell back to the silent WPM timer. The speaker now resolves
  the live provider lazily at speak time (supplier); same fix in the Read
  tab.
- **Change:** tap no longer play/pauses — tap selects a line (highlight +
  orange bar at its left start); play starts from the line's first word.
  Tap in the centre selects the current line.
- **Change:** centre gestures unified in one pointer scope (a second finger
  fought separate tap/drag detectors) — pinch (two fingers, playing or
  paused) changes font size by finger-span ratio; swipe font step 2sp →
  8sp (full 14–48sp range in ~4–5 swipes).
- **Add:** settings gear in the Lite topbar opens a settings-only panel
  (speed, font size, chunk size, style, sound, around-text); the reader
  hides entirely and is not interactable while settings show. No translate
  panel yet (placeholder, no backend) — two shells (translate left, read
  right) come later.
- **Add:** around-text toggle ("Hiện text xung quanh", settings) — while
  paused in Focus, shows the words around the current slide (±150 words)
  with the slide highlighted. Not a new style.
- **Fix:** expand-menu Capture row now follows the mode toggle at once —
  label AND action update immediately in the open menu (the row used to
  freeze both at menu-open time, so Capture did the old mode's action).
  Toggle-row mode name is orange + underlined. Speak-mode label renamed
  "Capture Clipboard Now" → "Capture Clipboard to Speak" (symmetric with
  "Capture Clipboard to Read"); Home Discover text updated to match.
- **Add:** Smart Sidebar auto-tuck — 4s after the last touch it tucks back
  to a half-peek at the edge (still visible + tappable). This is a tuck,
  NOT a hide — the 8-minute auto-hide stays removed.
- **Not done:** speed/process slider (deferred by Manh — done in round #2
  below as chip→slider); translate panel (no backend).

### Lite improvements round #2 (2026-12-02)
- **Fix:** Basic Reading pinch zoom was dead — Basic rows' `clickable`
  consumed the down event, so the parent gesture loop never started. The
  loop now takes the down event unconsumed; pinch works playing and
  paused, same as RSVP Focus.
- **Change:** RSVP swipe up/down is continuous now — font size follows the
  drag distance live on the same scaling path as pinch (25px ≈ 1sp); the
  discrete ±8sp jump per swipe is gone. Swipe changes font only while
  playing; while paused it still scrolls.
- **Fix:** around-text in RSVP Focus while playing — the toggle only showed
  context while paused. Playing Focus now shows the words around the slide
  above and below the centred chunk (≤20 words each side) when the toggle
  is on; toggle off keeps the bare chunk. Paused view unchanged.
- **Fix:** Lite read only the first sentence, then stopped — every phrase
  re-emitted `speechStarting`, the one-voice hook stopped the provider,
  and the next phrase's `speak()` never completed (`onStop` was never
  forwarded). `speechStarting` now fires once per play session and the
  provider forwards `onStop`; Lite chains through the whole text like
  in-app. (In-app was already correct — untouched.)
- **Change:** one shared reader settings store (`ReaderSettingsStore`) for
  Lite + Read tab — speed, font size, chunk size, style, around-text and
  speaker are the same value on both surfaces. Default speed 500 → **236
  WPM** (range 50–2000 unchanged). Settings stay in-memory (no
  persistence).
- **Change:** speed chip at the left end of the control row — tap swaps the
  whole row for a slider; the number updates live while dragging; release
  commits at the release position and the controls return at once (no
  extra tap); tapping the number (or the reading area) dismisses without
  changing the value. Play and the Style chip swap positions in the same
  row. Settings-panel sliders show the live dragging value.
- **Change:** settings panel strings are English now (Reading settings,
  Font size, Words per slide, Reading style, Sound, Show surrounding
  text). Vietnamese comes with the app language later.
- **Change:** names — in-app is **Read Full**, overlay is **Read Lite**
  (Lite panel); the bottom-bar tab stays **Read**.
- **Change:** Read tab top buttons are icon-only (Reload, Open Lite).
- **Fix:** bubble menu dismiss by outside tap / bubble tap left the bubble
  popped out forever — only `dismissMenu()` cleared `menuPopup`, so the
  stale reference blocked the auto-tuck guard. The dismiss listener now
  clears it; the menu close restores the edge dock and schedules the 4s
  tuck.
- **Change:** the Reader speaker on/off is one shared value across Lite +
  Full (via the shared settings store). Speak's speaker is separate and
  untouched.
- **Add:** system Back exits the Lite panel like X (window now takes
  focus; Back works from the reader and from its settings). Home is NOT
  done — no reliable system signal exists (the close-system-dialogs
  broadcast is deprecated since Android 12; focus loss cannot tell Home
  from tapping the app under the panel); only opt-in signals could do it
  (AccessibilityService window-state events, UsageStats polling).
- **Add:** Read Full topbar gear opens the same shared settings panel as
  Lite (`ReaderSettingsPanel`, now a public shared composable in
  `ui.read`) — one component, one settings set; layout may differ per
  surface.
- **Change:** shorter bubble menu labels — "Smart Bubble For:" →
  "Use Bubble For:" (Settings + expand menu share the setting);
  "Capture Clipboard to Speak/Read" → "Speak/Read From Clipboard"
  (icons kept; the row still shows the opposite action and follows a mode
  toggle in the open menu).
- **Docs only:** Smart Bubble two-position concept (future, not built) +
  current bubble/sidebar architecture recorded in
  `docs/FEATURES/SMART_BUBBLE.md` / `SMART_SIDEBAR.md`; RSVP reader
  concepts (one shared engine, two surfaces) in `docs/FEATURES/FAST_READ.md`
  and `docs/ARCHITECTURE.md` §5.12.
- **Not done:** Home exits Lite (above); translate panel (no backend).

### Lite improvements round #3 (2026-12-02)
- **Change:** Smart Sidebar auto-tuck 4s → 3s (`AUTO_TUCK_DELAY_MS`,
  log + KDoc + docs; the ~2s menu-stays-open delay is untouched).
- **Fix:** Read tab (Full only) in dark mode — RSVP Focus text used the
  default color (black) because the tab has no `Surface` ancestor, so it
  was unreadable on the dark background. Focus texts + control icons +
  settings-panel labels now use explicit `onSurface` colors (same pattern
  Basic Reading already used). Lite untouched — its background is always
  that color.
- **Fix:** bubble tap in Fast Read mode forced the speaker on
  (`startReadingAloud` called `setSpeechEnabled(true)`), overwriting the
  saved OFF in the shared store. That line is deleted: Lite still
  auto-plays on tap, but silently on the WPM timer when the speaker is
  OFF, with voice when ON. Speak path untouched (tap = speak at once).
- **Change:** Read tab Active text moved into the top row, 1 line with
  ellipsis (saves a whole row); the "ActiveText: " prefix and the manual
  80-char cut are gone.
- **Fix:** switching the reading style no longer mutes the speaker
  (`setStyle` dropped `setSpeechEnabled(false)`); style switch only
  changes the style.
- **Change:** font size max 48sp → 72sp (clamp in `setFontSizeSp` +
  settings slider; min 14sp, default 28sp; pinch/swipe clamp through the
  same setter).
- **Docs only (corrected 2026-12-02):** Lite already follows the app theme
  (System/Light/Dark) via `SeeLessTheme` + `MaterialTheme.colorScheme` —
  Manh observed it changing with dark/light live. The earlier "future
  maybe" note was wrong; no separate light-theme work is needed.

### Lite improvements round #4 (2026-12-02)
- **Fix:** Basic skipped whole sentences when a phrase failed to speak —
  the old fallback armed the WPM timer, which advanced a whole line (up
  to 12 words) in Basic. A failed phrase is now retried once, then the
  player steps exactly one phrase (never a line). Root cause: a stale
  `onStop`/`onError` from a previous utterance was misattributed to the
  new one (`AndroidTtsSpeechProvider` installed a fresh listener per
  `speak()` but only `onDone` checked the utteranceId), so `speak()`
  returned false spuriously. Stale callbacks are now fenced by
  utteranceId; the redundant `provider.stop()` in the speak-cancellation
  catch is removed.
- **Fix:** Tests #67 red on the old test `speech failure falls back to
  timer for that unit` — it asserted the removed timer fallback. The
  test now asserts the new behavior (retry, then step one phrase) in
  Slide mode, matching the Line-mode test.
- **Change:** one voice works both ways now — Speak starting pauses the
  reader (`SeeLessApp.pauseReaders()` — Lite + Read tab). Before, only
  reader-start stopped Speak; Speak-start flushed the reader's audio
  and the reader fell back to its timer.
- **Change:** two reading styles become four — **Focus 1** (new: paused
  shows the playing layout, around-text shown fully like a paper page),
  **Focus 2** (the old RSVP Focus, renamed: paused shows the full
  content, tap selects a word, around-text 3 lines each side while
  playing), **Basic 1** (the old Basic Reading, renamed: tap selects a
  line), **Basic 2** (new: tap selects a word). Default style is Focus
  2. The style chip cycles Focus 1 → Focus 2 → Basic 1 → Basic 2; the
  settings panel lists all four. Display label is Focus; "RSVP" stays
  the engine name in code and docs.
- **Add:** tap a word (Basic 2, Focus 2 paused) selects it (highlighted;
  Play starts from it); long-press the word opens the Android system
  text-selection menu (Google Translate) via `SelectionContainer`.
- **Add:** horizontal-drag scrub (all four styles, Lite + Full, playing
  or paused) — the single horizontal swipe type; the old sentence-jump
  swipe is gone. The pointer steps with the finger (Focus ~1 word per
  10px, Basic 1 line per 50dp, remainder carries over), the voice pauses
  during the drag, the control row shows the process bar, and release
  resumes only if it was playing. Basic auto-scroll glides to the focus
  line while scrubbing.
- **Docs only:** `ReaderViewModel.kt:59` KDoc corrected (style switch
  keeps the word and the speaker — the old "stops the sound" line dated
  from before round #3).

### Lite improvements round #5 (2026-12-02)
- **Change:** scrub direction reversed in all four styles — drag right
  is now forward, drag left is back (live test 2026-12-02: the
  page-turn direction felt backwards). Thresholds unchanged (Focus ~1
  word per 10px, Basic 1 line per 50dp, remainder carries over). The
  stepping is now a pure function (`scrubSteps`, `ReaderContent.kt`)
  with a unit test asserting the new direction.
- **Change:** Focus 1 playing around-text 2 → 3 lines each side (Focus
  2 already showed 3).
- **Change:** Focus 1 paused around-text is now the whole document
  around the slide (scrollable, like a paper page) — it was capped at
  20 words each side, which showed as 4–5 lines. The 20-word cap stays
  while playing.
- **Add:** Focus 1 paused — a vertical drag starting on the centred
  chunk changes the font size smoothly (continuous, same path as
  pinch); a drag starting on the around-text scrolls it instead. The
  gesture loop takes the chunk drag before the axis locks so the text
  does not scroll under the finger first.
- **Fix:** Focus 2 long-press showed the selection handles but the
  system menu never appeared (live test 2026-12-02). The word tap
  detector used `detectTapGestures`, which consumes the press — the
  only custom consumption in the selection path — so the
  `SelectionContainer` long-press could not reliably reach the system
  toolbar. The detector now never consumes the press and only fires
  for short taps (a hold past the long-press timeout is a system
  selection, not a tap). No custom menu: the system floating toolbar
  (ActionMode) shows Google Translate.

### Lite improvements round #6 (2026-12-03)

- **Change:** settings "Font size" is now "Focus font size" (same slider,
  14–72sp, default 28sp); new "Context size" slider — around-text size
  as a % of the focus size, Mac-style (default 40%, options
  25/30/35/40/50/60/75/100), replacing focus−8sp (floor 12sp kept).
  New `contextSizeRatio` setting (`ReaderSettings` + store + setter).
- **Change:** "Show surrounding text" defaults to on (was off). The
  store is in-memory only, so the default applies on every launch.
- **Change:** Focus 1 paused keeps the focus line centred between the
  two around-texts while scrubbing — the `FocusWithContext` column
  scrolls to follow the chunk as the word changes (pure
  `focusCenterScrollTarget` + `FocusCenterScrollTest`).
- **Add:** Lite topbar open-main-app button, left of the Settings gear
  — opens the main app and closes Lite (same launch pattern as the
  sidebar's `onOpenMainApp`).
- **Fix:** the system selection menu never appears (live test 2026-12-02
  + code/AOSP trace): the Lite overlay window has no `DecorView`, so
  `ViewRootImpl.startActionModeForChild()` always returns null; and
  Compose's toolbar only wires Copy/Paste/Cut/Select All and never
  receives the selected text, so it cannot add Translate. Round #5's
  detector fix was at the wrong layer. The app now draws its own menu
  via a custom `TextToolbar` (`ReaderTextToolbar` +
  `ReaderSelectionMenuHost`, `Popup` above the selection): Lite shows 2
  icon buttons (Translate + Copy); Full shows Translate (icon + text),
  Copy (icon + text), ⋮ opening Share + Search the web. No Select All
  anywhere (the app already got the full text from the clipboard).
  Translate opens Google Translate with the tapped word (drag selection:
  copy → read clipboard → open, target Vietnamese). The stale comment
  at `ReaderContent.kt` blaming the detector is corrected.
- **Change (2026-12-03, Manh's choice):** in Lite, Translate also
  hides the panel — the overlay would otherwise cover the browser's
  Translate page. `ReaderTextToolbar` takes an `onHideLitePanel`
  callback (same lambda pattern as `openUrl`); Lite wires the
  manager's `hide()`, Full wires a no-op. Hiding is stop + exit, like
  X: reading stops and the position resets to the start; the Smart
  Bubble stays, and reopening Lite re-reads from the beginning (no
  resume — nothing invented). Search the web and Share do not hide the
  panel.
- **Add:** celebration on finish (Mac §14.5 formats, SeeLess name +
  repo link): Full shows "Congratulations! You just read X words in Y
  minutes, Z seconds!" + Lottie party-popper confetti + a 6-platform
  share row (Facebook, Threads, X, Reddit, LinkedIn, Mail) above the
  progress bar; Lite shows congratulations + confetti in the panel for
  ~3 s, then exits (bubble stays). Real word count + elapsed time
  (`ReaderViewModel` tracks wall-clock seconds from first play to
  `player.finished`, injectable clock for tests). Confetti is
  `lottie-compose` 6.7.1 + `res/raw/confetti.json` ("Free confetti on
  transparent background", Sportbank Design, LottieFiles, free under
  the Lottie Simple License), played once.
- **Change:** celebration confetti no longer uses Lottie —
  `lottie-compose` 6.7.1 + `res/raw/confetti.json` are gone;
  `CelebrationAnimation` is now a hand-drawn Canvas particle burst
  (one 3 s upward burst: gold stars ~15%, streamers ~18%,
  circles/rectangles; rotates, falls with gravity, fades out — the Mac
  recipe). Why: Lottie was confirmed as the trigger of the CI lifecycle
  failure — Build #92 went green without it, Build #93 went red with
  the exact same `lifecycle-viewmodel-2.8.7.aar` error after restoring
  it byte-identically; 6.7.1 is already the latest lottie-compose, so
  no upgrade path. The dependency-tree dump (Build #95) was cancelled
  as moot. UI-only change, no unit tests; live checklist — burst fires
  once on finish in Full + Lite, shapes visible, Lite panel exits
  after ~3 s.
- **Fix:** first CI run on the round (Tests #81 + Build #82, head
  `56e5a35`) failed at compile: the injectable wall-clock constructor
  param was named `clock`, colliding with the existing `CoroutineTicker`
  property of the same name in `ReaderViewModel` (conflicting
  declarations). Renamed the param to `wallClock` (test updated the
  same way).
- **Fix:** `ReaderSelectionMenuHost` returned early before its
  `remember` calls when the menu was hidden, so the hook count changed
  between compositions — the menu could crash the first time it
  appeared. The hooks now run before the early return.
- **Fix:** celebration elapsed text said "1 minutes, 30 seconds" —
  the formatter only singularized minutes when seconds were 0.
  Singular for 1 in minutes and seconds now ("1 minute, 1 second");
  `completionText` delegates to the same formatter so the
  congratulations line matches.
- **Fix (test):** Build #90's other 2 failures were a wrong test setup,
  not production code — `ReaderViewModelTest` builds the ViewModel on
  `backgroundScope`, and `advanceUntilIdle()` deliberately skips
  background-scope tasks (coroutines-test 1.9.0 only runs foreground
  events), so `uiState` stayed frozen at its initial value and the
  ticker never ticked. Proven with a standalone repro of the same
  `combine`+`stateIn` wiring and the 1.9.0 source; the player/ticker/
  finish wiring is fine (`WordPlayerTest`). The tests now pump with
  `runCurrent()` + `advanceTimeBy()`; expectations unchanged.

### Lite improvements round #6 follow-up (2026-12-03)

- **Correction:** the Translate text-loss bug is in BOTH Lite and
  Full, not Full-only (Manh 2026-12-03 05:18: Lite opens the
  Translate app empty too; the "ngon" in Lite was our own TTS
  speaking the selected word correctly). The earlier "Lite works,
  Full broken" framing is wrong — discarded. Suspected cause
  (UNVERIFIED): the web URL
  `translate.google.com/?sl=auto&tl=vi&text=...&op=translate` is
  intercepted by the Google Translate app via App Links, which may
  ignore the `text` param. No source found confirming it; needs a live
  device test to confirm.
- **Research (no code change yet):** Manh wants the Google Translate
  FLOATING panel (Tap to Translate), not the full app. Findings
  (Google Translate Help + Android docs): Tap to Translate cannot be
  opened directly by another app — no public intent/API; it is
  triggered by a CLIPBOARD CHANGE (the Translate app's service watches
  the clipboard, then shows its bubble; tapping the bubble opens the
  floating panel above every app, including our Lite panel). It needs
  Tap to Translate enabled in the Translate app's settings +
  "Display over other apps" allowed. Reliable text-delivery options:
  (A) copy the text → Google's bubble appears → tap it (only path to
  the floating panel; recommended); (B) `ACTION_PROCESS_TEXT` +
  `EXTRA_PROCESS_TEXT` (opens the Translate app pre-filled, full app,
  not the panel); (C) `ACTION_SEND` + `EXTRA_TEXT` (share sheet →
  Translate pre-filled, full app); (D) keep the web URL (works in a
  browser; App Links handoff unverified); (E) `ACTION_TRANSLATE`
  (API 29+, system translate action, handler-dependent). Awaiting
  Manh's decision — the Translate button is UNCHANGED.
- **Paused:** "hide the Lite panel on Translate" (remote `a4a39a9`)
  is PAUSED pending that decision — if Translate becomes copy →
  Google's floating panel floats ABOVE our panel, hiding ours is
  wrong. Do not revert yet; decide after the mechanism is chosen.
- **Change (2026-12-03, mechanism chosen):** Translate now opens
  Google Translate's FLOATING popup directly — no bubble, no clipboard
  copy. `ReaderTextToolbar.translate()` fires an explicit
  `ACTION_PROCESS_TEXT` intent to the Translate app's pop-over
  activity `com.google.android.apps.translate.copydrop.CopyDropActivity`
  with the selected text (`key_text_to_be_translated` + `to=vi`, plus
  the standard `EXTRA_PROCESS_TEXT`) — the same popup the system
  selection menu opens, and it works even with the Tap to Translate
  bubble switched off, as Manh observed. Fallback: when the Translate
  app (or its popup activity) is absent, the web URL opens instead
  (`queryIntentActivities` guard also covers a renamed popup activity
  in a newer Translate version; a `<queries>` PROCESS_TEXT entry was
  added to the manifest). The "hide the Lite panel on Translate"
  behavior is REMOVED (the `onHideLitePanel` plumbing is gone): the
  popup floats ABOVE our panel, so closing it returns to the reading
  position — hiding would have stopped playback and reset to word 0.
  Research notes: the system menu's own Translate action is AOSP's
  `IntentFactory.insertTranslateAction` — `Intent(ACTION_TRANSLATE)` +
  `EXTRA_TEXT` — but the handler is the device's default translator
  (the Google App in the 2019 XDA teardown), NOT verified to be the
  popup, so the code targets the popup directly; the popup component +
  extras come from textfairy's shipped `Translator.java`
  (renard314/textfairy), corroborated by a KOReader report that
  PROCESS_TEXT opens the overlay exactly like Tap to Translate. The
  component + extras are the Translate app's undocumented internals —
  live test on Manh's phone is the real verification. (This also
  corrects the research note's option (B) above: generic implicit
  PROCESS_TEXT opens the app, but the explicit intent to
  CopyDropActivity opens the popup.)
- **Change (2026-12-03, Manh's decision — supersedes the bullet
  above):** the CopyDropActivity implementation (remote `aed769d`) is
  REPLACED before live test — no hard-coded Translate activity class,
  no internal `key_*` extras, no `ACTION_TRANSLATE`. Translate now
  fires `ACTION_PROCESS_TEXT` (`EXTRA_PROCESS_TEXT` + readonly) and
  resolves the Translate activity AT RUNTIME via
  `queryIntentActivities` (the `com.google.android.apps.translate`
  entry, pinned with `setClassName`, so no app chooser) — the same
  intent the system selection menu fires, opening Translate's
  dialog/floating-themed panel, working with Tap to Translate switched
  off. Fallback: when the Translate app is absent, the web URL opens
  instead (the URL is fallback-only now — it is also the confirmed
  cause of the empty-open bug: `?text=` is a web-SPA parameter the
  app's native handler does not read). The "hide the Lite panel on
  Translate" behavior is KEPT (the `onHideLitePanel` plumbing is
  restored): the PROCESS_TEXT panel is a dialog-style activity (a
  normal app window, UNDER the overlay), so the panel must hide for
  it to be visible. Evidence: research report
  `research_notes/google-translate-floating-panel-triggers-20261202-2235`
  (AOSP `Editor` PROCESS_TEXT chain, Google Developers Blog 2015,
  dev.to 2021, cgeo live code; `ACTION_TRANSLATE` not evidenced to
  reach Translate). **Test fix:** Builds #106/#107 went red at "Run
  unit tests" because the new tests touched `Intent`/`ResolveInfo`
  directly — android framework classes are stubs on the JVM (any call
  throws). The intent-shape + resolver tests are removed; only the
  toolbar wiring (lambda injection) is unit-tested, and the intent +
  resolver are covered by live test (tap Translate → panel opens with
  the word; no Translate app → web URL).
- **Verified on device (2026-12-03, Android 17):** `pm
  query-activities --user 0 --components -a
  android.intent.action.PROCESS_TEXT -t text/plain` shows the
  Translate entry as
  `com.google.android.apps.translate/.copydrop.gm3.TapToTranslateActivity`
  — the class name has changed across versions (TranslateActivity →
  translation.TranslateActivity → copydrop.gm3.TapToTranslateActivity),
  so runtime resolution (never a hard-coded class) is required, as
  implemented. `ACTION_TRANSLATE` on the same phone also resolves to
  the Google App
  (`com.google.android.googlequicksearchbox/.ImplicitTranslateSearchEntrypointInternal`),
  so it could land in the Google app or a chooser — PROCESS_TEXT
  pinned to the Translate package stays the right path. SeeLess itself
  is a PROCESS_TEXT handler
  (`com.seeless.ai.speech/.clipboard.TextCaptureEntryActivity`), so the
  package filter is essential — never take the first result.
- **Change:** share icons are hand-drawn now (Mac `ShareRowView`
  .`shareIcon`, same design — SF Symbols has no brand icons): a bold
  letter in a 28dp colored circle (Facebook white "f" 15sp on
  #1778F2; Threads "@" 15sp adaptive; X "X" 13sp adaptive; Reddit
  white "R" 15sp on #FF4500; LinkedIn white "in" 11sp on #0A66C2;
  Mail envelope 13dp on a faint circle). Adaptive colors follow the
  theme (onSurface/surface). Same tap behavior (share URL / mail
  app), no asset, no dependency (`Icons.Filled.Email` is in the
  already-present material-icons-extended). `shareIconSpec` is a pure
  function, covered by `ReaderCelebrationUiTest`.
- **Add:** Lite celebration now has the same share row (Full already
  had it) — confetti + congratulations + share icons in the panel for
  ~3 s, then it exits as before (bubble stays). The exit timer is
  UNCHANGED (Manh's decision).
- **Change:** displayed version is now short version + CI build
  number, e.g. "0.9.12 (Build 102)", in Settings About & Support and
  the Home Developer / Project card (was the hand-written
  `VERSION_NAME` const). `BuildConfig.SHORT_VERSION` is the leading
  X.Y.Z of `versionName` and `CI_BUILD_NUMBER` is `GITHUB_RUN_NUMBER`
  ("local" for local builds) — both set in `build.gradle.kts`, no
  workflow change. `displayVersion` is a pure function, covered by
  `HomeAppInfoTest`.
- **Add:** the same share row (same `ShareRow` + hand-drawn icons, no
  second copy) at the end of Settings About & Support and in the Home
  Developer / Project card, after the version line — like Mac, whose
  `ShareRowView` is in both the completion window and the About tab.
  The text is the tagline (structured headline fields, same words as
  `TAGLINE`; no read stats here), the shared link is the SeeLess repo
  as always. `ShareRow` now takes the resolved `text` (callers pass
  `shareText(...)` or the tagline).

## 0.9.12-FreePlan-Stable-Release-OK (2026-12-01)

### Lite overlay crash fix (2026-12-01)
- **Fix:** Lite overlay crashed on open (`IllegalStateException:
  ViewTreeLifecycleOwner not found from ComposeView`) — 5 identical
  crashes on the device (logcat 2026-12-01 12:36–13:36), both launch paths
  (Read tab button + bubble tap). Cause: the `ComposeView` was added to
  `WindowManager` (`TYPE_APPLICATION_OVERLAY`) with no `LifecycleOwner`
  in the view tree, so Compose could not create its recomposer at attach.
- **Fix:** new `OverlayLifecycleOwner` (`LifecycleOwner` +
  `ViewModelStoreOwner` + `SavedStateRegistryOwner`, backed by
  `LifecycleRegistry` / `ViewModelStore` / `SavedStateRegistryController`);
  `LiteReaderOverlayManager` attaches it to the `ComposeView` before
  `addView` (create → start → resume) and tears it down in `hide()`
  (pause → stop → destroy). The three owners come from
  `lifecycle-runtime` / `lifecycle-viewmodel` / `savedstate`
  (declared as direct `:app` dependencies — see Correction 3 below).
  Bubble overlays are plain Views, unaffected.
- **Tests:** `OverlayLifecycleOwnerTest` (JVM: INITIALIZED → RESUMED,
  destroy → DESTROYED, registry restored); `:app` gains
  `testImplementation("junit:junit:4.13.2")` like `:reader`.
- **Correction:** the first push declared `viewModelStore` twice (private
  backing property + override) — a compile error, Tests #25 + Build #26
  red; folded into a single `override val viewModelStore`. Tests #26 +
  Build #27 still red (exit 1) on the corrected push — the failing step
  log is needed to identify the remaining error (job logs unreadable
  from the agent VM).
- **Correction 2:** Tests #26 + Build #27 failed at
  `:app:compileDebugKotlin` — `Unresolved reference` for the three
  `ViewTree*` owner classes in `LiteReaderOverlayManager`. The classes
  live in `lifecycle-runtime` / `lifecycle-viewmodel` / `savedstate`
  (checked against the official AndroidX API surface files), but the
  transitive copies are not on `:app`'s compile classpath, so `:app`
  now declares all three directly (`lifecycle` 2.8.7,
  `savedstate` 1.2.1 — the version `activity` 1.9.3 itself uses).
  Superseded by Correction 3 — the direct declarations did not fix it.
- **Correction 3:** Tests #27 + Build #28 still failed with the same 6
  `Unresolved reference` errors despite the direct declarations.
  Verified against the real AARs on Google Maven: `lifecycle-runtime`
  / `lifecycle-viewmodel` 2.8.7 are KMP shells — their `.aar` contains
  only `AndroidManifest.xml`, no `classes.jar`; the real classes live
  in `lifecycle-runtime-android` / `lifecycle-viewmodel-android`
  (verified to contain `ViewTreeLifecycleOwner.class` /
  `ViewTreeViewModelStoreOwner.class`), reached via `available-at` in
  the `.module` metadata. That indirection does not deliver the classes
  onto `:app`'s compile classpath in this project (evidence:
  `lifecycle-runtime-ktx`, present from the start, never provided them
  either). Fix: `:app` now depends on the `-android` artifacts
  directly; `savedstate` stays as-is (its AAR does contain the class,
  so its unresolved error is still unexplained — awaiting CI).
- **Correction 4:** Tests #28 + Build #29 still red with the same 6
  errors on the direct `-android` deps, so a temporary DIAG-CP hook
  printed the real resolved `:app` `debugCompileClasspath` (Tests #31,
  run 46606792381): all of `lifecycle-runtime` / `-android`,
  `lifecycle-viewmodel` / `-android`, `savedstate` 1.2.1 and
  `lifecycle-common` 2.8.7 are present (87 components) — the
  "missing dependency" theory is dead; the fault is in artifact /
  variant selection between the resolved graph and the Kotlin
  compiler's classpath. Fix: `dependencySubstitution` in
  `android/app/build.gradle.kts` maps every `lifecycle-runtime` /
  `lifecycle-viewmodel` reference (direct + transitive) to the real
  `-android` artifacts; the DIAG-CP hook is removed in the same
  commit. Awaiting CI.
- **Correction 5:** Tests #32 + Build #33 still red with the same 6
  errors on the substitution — the facade theory is dead; 4 dependency
  approaches failed byte-identically, so the cause is not the
  declarations. Next hypothesis: the toolchain. Fix: Gradle wrapper
  8.9 -> 8.10.2 — the newest Gradle that still fits AGP 8.7.2 +
  Kotlin 2.0.21 (KGP 2.0.21 supports Gradle only up to 8.10; Gradle
  9.x needs AGP 9.x + Kotlin 2.2+, a much bigger upgrade). AGP,
  Kotlin and all dependency versions untouched. Awaiting CI.
- **Correction 6:** Tests #33 + Build #34 still red with the same 6
  errors on Gradle 8.10.2 (log-verified) — the toolchain theory is
  dead; 5 dependency/toolchain approaches failed byte-identically.
  The one thing never measured is which artifact FILES the Kotlin
  compiler actually receives, so a temporary DIAG-FILES hook now
  prints every resolved file on `:app`'s `debugCompileClasspath`
  (two artifact views with explicit `artifactType`:
  `android-classes-jar` + `jar`, plus a zip check for the three
  `ViewTree*` classes inside the lifecycle/savedstate files). The
  hook is temporary and must be removed in the fix commit. Awaiting
  CI.
- **Correction 7:** Tests #34 (run 46616174124) red at SCRIPT
  compilation, not Kotlin compilation — the first DIAG-FILES hook
  broke the build script itself: `incoming.artifactView` used the
  wrong receiver and `java.util.zip.ZipFile` was used without an
  import (Kotlin DSL scripts do not auto-import `java.util.*`), 5
  errors at lines 102–116, no DIAG-FILES line printed. Fix: hook
  replaced with the simplest possible version — `configurations
  .getByName("debugCompileClasspath").files` (no `artifactView`, no
  attributes) plus the same zip check, now with a proper `import
  java.util.zip.ZipFile` at the top of the script; fully
  try/catch-guarded as before. Awaiting CI.
- **Correction 8:** Tests #35 (run 46620794505) — the simple `.files`
  resolution failed with `Could not resolve all files for
  configuration ':app:debugCompileClasspath'` — per the official
  Gradle docs this is the textbook signature of variant ambiguity
  (the empty KMP facade AAR vs the real `-android` AAR). Fix: hook
  v3 resolves the same configuration through the documented lenient
  artifact view — `incoming.artifactView { isLenient = true }.files`
  (Kotlin DSL property; the Groovy form `lenient(true)` would break
  the script). Same zip check, same try/catch guard. Awaiting CI.
- **Correction 9:** Tests #36 — DIAG-FILES v3 verdict: the `-android`
  artifacts ARE on `:app`'s `debugCompileClasspath` (47 files incl.
  `lifecycle-runtime-release.aar`, `lifecycle-viewmodel-release.aar`,
  `savedstate-1.2.1.aar`) and the zip check confirmed all three
  `ViewTree*` classes ARE inside those files — yet
  `:app:compileDebugKotlin` still fails with the same 6 `Unresolved
  reference` errors. No dependency declaration will fix this; the
  fault is in how the Kotlin compiler consumes these KMP artifacts.
  Fix (workaround, flagged plainly): `LiteReaderOverlayManager`
  no longer references the `ViewTree*` classes directly — a small
  `setViewTreeOwners` helper calls their `set` methods via
  reflection (`Class.forName` + the 2-parameter `set`, whole body
  try/catch-guarded and logged, never fatal). Runtime is fine: the
  main app uses `ViewTreeLifecycleOwner` normally, so the classes
  are in the APK and reflection finds them. The DIAG-FILES hook is
  removed in the same commit. Awaiting CI.
- **Correction 10:** Build #38 green (reflection workaround compiled —
  the 6 `Unresolved reference` errors are gone) but Tests #37 (run
  46625036649) failed on exactly 2 tests, both in
  `OverlayLifecycleOwnerTest` (`startsInitialized_thenMovesToResumed`,
  `destroyMovesToDestroyed`): both fail at the constructor —
  `LifecycleRegistry.addObserver` enforces the main thread via
  `ArchTaskExecutor`, which calls `Looper.getMainLooper()`, a stub that
  throws on plain JVM unit tests. Fix (test-only, main code untouched):
  `OverlayLifecycleOwnerTest` now uses `InstantTaskExecutorRule` from
  `androidx.arch.core:core-testing:2.2.0` (`testImplementation` only).
  Awaiting CI.

### CI trigger + reader core (2026-12-01)
- **CI:** `test.yml` / `build.yml` run on pushes to `main` + `feature/**`;
  branch Build artifact is `SeeLess-Android-<run>-branch`
  (main keeps `SeeLess-Android-<run>`)
- **New module `:reader`:** `RsvpEngine` (tokenizer, slides/phrases/lines/
  sentences, delay formula, ORP pivot) + `TokenIndexMap` (unit partitions,
  binary-search lookups, word char spans for `onRangeStart` mapping) +
  `WordPlayer` (shared `currentWordIndex`, WPM timer driver, `SpeechProvider`
  speaker adapter with per-utterance word timing + phrase fallback)
- **Provider:** `AndroidTtsSpeechProvider` forwards
  `TextToSpeech.onRangeStart` (API 26+) to `SpeakListener.onRangeStart`;
  offsets are chunk-relative (reader phrases are one chunk)
- **Settings:** `bubbleMode` pref (`speak`/`fast_read`, default `speak`) +
  "Smart Bubble For" chips in the Core toggles card (same setting the bubble
  menu toggle will write)
- **Lite overlay:** `ReaderViewModel` (one ViewModel for Lite + Read tab,
  WPM/chunk/style/font settings, sentence seek) + `LiteReaderPanel`
  (topbar with drag handle + X, ORP Focus / Basic lines, tap pause/resume,
  swipe font size + sentence seek, WPM slider) + `LiteReaderOverlayManager`
  (centred `TYPE_APPLICATION_OVERLAY` window, auto-hide on finish); wired in
  `SeeLessApp` (bubble launch comes in step 9)
- **Read tab:** `ReadScreen` (own `ReaderViewModel`, ActiveText auto-load
  once + Reload, "Open Lite overlay" test path) + `ReaderContent` /
  `ReaderControls` shared with the Lite panel; pager swipe off on the Read
  tab so its own left/right swipes move between sentences
- **Tests:** `RsvpEngineTest` (tokenizer, phrases/lines/sentences, delays,
  ORP, document), `TokenIndexMapTest` (partitions, lookups, clamping, char
  offsets), `WordPlayerTest` (timer/speech advance, pause/resume, seek,
  stale callbacks, fallback, sentence seek, rate mapping) with fake clock
  and speaker
- **Fix:** `WordPlayer` implementation renamed to `DefaultWordPlayer` — it
  redeclared the interface name (self-implementation cycle), breaking the
  build (`Tests` #17 / `Build` #18 red on the same cause)
- **Docs:** new `docs/FEATURES/FAST_READ.md`; Fast Read section in
  `docs/TASK_QUEUE.md`; branch-work note in `docs/PROJECT_STATE.md`
- **Bubble wiring (step 9):** bubble tap branches on `bubbleMode`
  (Fast Read → focused capture opens Lite, no Speak, no main app) +
  expand-menu toggle row first ("Smart Bubble For: Speak / Fast Read",
  label flips in place, menu closes after ~2s) — same `bubbleMode`
  setting as Settings
- **Fix:** `ReaderViewModel` `combine` restructured (nested: 4 player flows
  + 3-flow outer) — coroutines 1.9.0 has NO 6-flow `combine` overload
  (max 5; verified in the 1.9.0 sources, `Zip.kt`); the explicit type
  arguments in `ac6f0cf` could not fix a missing overload (`Tests` #20 /
  `Build` #21 red, same single root cause). `Build` #22 green after the
  fix (artifact `SeeLess-Android-22-branch`); `Tests` #21 failed on
  13 test-logic failures, fixed in the same round: `RsvpEngineTest`
  expected slide 0 to be a full sentence at `chunkSize = 1` (1-word
  slides, so slide 0 is "One"); `WordPlayerTest` `FakeSpeaker.stop()`
  cleared the pending list so `completeSpeak(1)` indexed out of range
  (defers now kept, only cancelled); players are created in
  `backgroundScope` so the 3 never-ending collectors don't fail `runTest`
  (`UncompletedCoroutinesError`). The `backgroundScope` part was wrong:
  the player's collectors/speak jobs never ran in `backgroundScope`, so
  all 11 `WordPlayerTest` bodies failed (`Tests` #22, `AssertionError` +
  `IndexOutOfBoundsException` — word index never advanced, speak never
  called). Reverted to the test scope; the player now owns its collector
  jobs and exposes `close()`, which the tests call at the end of each
  body (`DefaultWordPlayer` only — production cleanup still rides on the
  ViewModel scope)
- **Tap-to-read auto-play + inverted Capture row (Manh 2026-12-01):**
  tap in Fast Read mode opens Lite and reads aloud at once (speech on,
  like Speak); `LiteReaderOverlayManager.show(..., autoPlay)` + the
  capture activity passes `autoPlay = true` for the bubble path only
  (Read tab "Open Lite overlay" stays paused). The expand-menu Capture
  row now does the opposite of the tap mode — Speak mode → Fast Read
  ("📖 Capture Clipboard to Read"), Fast Read mode → Speak
  ("🔊 Capture Clipboard Now") — label and action fixed at menu-open time
  so they always agree
- **Merged to main 2026-12-01** — branch rebased onto new main `948f5b7` in the merge; Tests #38 + Build #39 green; live-tested by Manh 2026-12-01 (RSVP + bubble for RSVP stable).

### Bubble: remove auto-hide timer, tuck to edge after drag
- **Removed `IdleReadyTimeout`** (policy + tracker + wiring + test): Manh decided the 8-minute auto-hide fights app behavior — the bubble disappearing removes the user's interaction button. Bubble now stays until the user hides it.
- **Fixed drag release**: after dragging the bubble off the edge and releasing, it snapped to the edge at full size (`snapToEdge(halfRetract = false)`, "no half-peek"). It now tucks to the EdgeIdle half-peek when idle, same rule as the menu-dismiss and `show()` paths; full tab while Playing/Paused.
- Docs updated in the same round (`AI_CONTEXT.md`, `ARCHITECTURE.md`, `FEATURES/SETTINGS.md`, `STATE_MACHINE/SMART_BUBBLE_STATE.md`, `PROJECT_STATE.md`, `GIT-CI-BUILD-SETUP.md`, `TASK_QUEUE.md`).

## 0.9.12-FreePlan-Stable-Release-OK (2026-11-30)

### Architecture docs dual-file cleanup
- **`ARCHITECTURE-old-chatGPT-initial.md`**: updated in place for 0.9.12 source truth (Bubble tap=Capture+Speak, IdleReady timeout ENABLED=false, focused capture, AutoSpeak best-effort, DockRestore/HIT_PADDING, appendix)
- **`ARCHITECTURE.md`**: remains canonical medium SOT; points to long-form companion
- **Deleted** `ARCHITECTURE.snapshot-0.9.12-short.md` (redundant shorter copy)
- Only two architecture files remain under docs/
- **No production code changes**

## 0.9.12-FreePlan-Stable-Release-OK (2026-11-30)

### Changelog consolidation
- Migrated entire `WEB_REPORT/WEB_CHANGELOG.md` (+ `WEB_CHECKPOINTS.md` note) into **`docs/CHANGELOG.md`** historical appendix
- Deleted folder **`WEB_REPORT/`**
- Updated docs/tree references (`AI_CONTEXT`, `STRUCTURE_MAP`, `README`, `BUILD_FROM_ZERO`, `android/README`, `AGENT_HANDOFF`) — no longer point at WEB_REPORT
- **No production code changes**

## 0.9.12-FreePlan-Stable-Release-OK (2026-11-30)

### Architecture doc reconciliation
- Canonical `docs/ARCHITECTURE.md` rewritten in **detailed ChatGPT-initial structure** with **0.9.12 source truth**
- Archived prior short snapshot: `docs/ARCHITECTURE.md`
- Archived original Drive draft: `docs/ARCHITECTURE-old-chatGPT-initial.md` (historical)
- Corrected outdated claims: Bubble tap=Pause, guaranteed clipboard, 8-min hide always on, Seek, History
- Locked current facts: focused ClipboardCaptureActivity, LatestClipboardSnapshot, Smart Sidebar dock/HIT_PADDING, AutoSpeak best-effort, IdleReady ENABLED=false, ICON2+v5 adaptive, DEV entitlement
- **No production code changes**

## 0.9.12-FreePlan-Stable-Release-OK (2026-11-29)

### Docs handoff normalization
- Added `docs/AGENT_HANDOFF.md` for new-agent takeover
- Refreshed `TASK_QUEUE.md`, `BUILD_STATUS.md`, `PLAY_STORE_READINESS.md` to 0.9.12 / Icon2-v1
- Clarified icon ICON2 content vs v5 adaptive architecture in `PROJECT_STATE`
- AI_CONTEXT / AGENTS read-order point at handoff doc
- **No production code changes**

## 0.9.12-FreePlan-Stable-Release-OK (2026-09-23)

### Icon2-v1 — Replace launcher artwork with ICON2
- Visual masters (`assets/icon/SeelessAI-ICON-base-512.png`, `…-1024.png`) content replaced with approved **ICON2** artwork (filenames unchanged)
- Regenerated legacy `ic_launcher` / `ic_launcher_round` (full master) and adaptive `ic_launcher_foreground` (v5 inset ~66/108)
- Play Store icon updated from 512 master
- Adaptive background remains `#7024C7`; XML/manifest unchanged
- versionName / versionCode **40** unchanged

## 0.9.12-FreePlan-Stable-Release-OK (2026-09-23)

### HomeUX-PureDark-v8 — Custom Background UI micro-fix
- Title: **Dark Theme: Custom Background**
- Expand/collapse header only (no ON/OFF toggle); HEX Apply/Reset logic unchanged
- Description: Set Dark theme first; page background only; Light/Pure Dark unaffected
- versionName / versionCode **40** unchanged

## 0.9.12-FreePlan-Stable-Release-OK (2026-09-23)

### HomeUX-PureDark-v7 — Quick Start wording + Custom Background (DEV)
- Quick Start #6: **AI features are optional** (not "All features")
- Quick Start #2 + Home card: canonical name **Google Text-to-Speech**
- **Custom Background** (Developer / Testing only): Dark-derived page background HEX override (`#RRGGBB`); surfaces/cards/text/purple unchanged; does **not** affect Light or Pure Dark; not a 5th theme
- Pure Dark remains Dark + `#000000` only
- versionName / versionCode **40** unchanged

## 0.9.12-FreePlan-Stable-Release-OK (2026-09-23)

### HomeUX-PureDark-v6 — Icon architecture documentation hardening
- **Docs only** — no icon PNG/XML/manifest/source changes
- Primary SOT: `docs/DESIGN_SYSTEM/ICON_GUIDELINE.md` (three layers: Visual Master / Play Store / Android runtime)
- Documented **v4 failure:** full-bleed rounded-square master as adaptive foreground → OEM zoom/crop/double-mask
- Documented **v5 solution:** masters unchanged; adaptive FG = mechanical inset from 1024; legacy = full master; BG `#7024C7`
- Recorded **Xiaomi DEVICE_TEST PASS** for v5 visual match to approved 512/1024
- Future icon replacement procedure + “Do Not Repeat v4” agent rules
- `STRUCTURE_MAP.md` / `PROJECT_STATE.md` aligned with frozen v5 implementation

## 0.9.12-FreePlan-Stable-Release-OK (2026-09-23)

### HomeUX-PureDark-v5 — Adaptive Icon safe-zone fix (Option A)
- **Masters immutable:** `assets/icon/SeelessAI-ICON-base-512.png`, `…-1024.png` (byte-unchanged)
- **Play Store:** `marketing/play-store/icon/play-store-icon.png` remains identical to approved 512
- **Adaptive foreground (derived only):** regenerate `mipmap-*/ic_launcher_foreground.png` — master 1024 scaled proportionally to **66/108 (~61.1%)** of canvas, centered, transparent padding (no white, no recolor, no redraw)
- **Adaptive background:** keep `#7024C7` (`ic_launcher_background`)
- **Legacy** `ic_launcher` / `ic_launcher_round` density PNGs: **unchanged** full master
- Manifest / versionName / versionCode **40** unchanged
- OEM masks still vary; pixel-identical appearance across all launchers is not guaranteed

## 0.9.12-FreePlan-Stable-Release-OK (2026-09-23)

### HomeUX-PureDark-v4 — Approved app launcher icon
- Integrated approved masters `assets/icon/SeelessAI-ICON-base-512.png` (512×512) and `…-1024.png` (1024×1024); **do not modify or redesign**
- Android: adaptive `mipmap-anydpi-v26/ic_launcher(.xml|_round)` + density `mipmap-*/ic_launcher(.png|_round.png|_foreground.png)`; background `#7024C7`
- Manifest: `android:icon` / `android:roundIcon` → `@mipmap/ic_launcher` / `@mipmap/ic_launcher_round` (was system `ic_btn_speak_now`)
- Play Store marketing: `marketing/play-store/icon/play-store-icon.png` (512×512, identical to approved 512)
- Version unchanged: `0.9.12-FreePlan-Stable-Release-OK` / versionCode **40**

## 0.9.12-FreePlan-Stable-Release-OK (2026-09-23)

### HomeUX-PureDark-v3 — Google TTS minimum requirement + tab safe spacing
- Home: conditional **Google Text-to-Speech Required** panel when `com.google.android.tts` package is missing (PackageManager identity; hide when installed; refresh on resume)
- Quick Start: step for Google TTS install; Discover SeeLess unchanged (no duplicate requirements)
- Voices: Play Store provider display names resolved via PackageManager `loadLabel` when installed (not hard-coded English)
- Shared helpers on `AndroidTtsEngineDiscovery`: `GOOGLE_TTS_PACKAGE`, `isGoogleTtsInstalled`, `applicationLabel`
- Bottom safe spacing (24.dp) on Home / Speak / Voices (Settings/Plan already had spacing)
- versionName / versionCode **unchanged** (40)

### HomeUX-PureDark-v1 — Home/Speak/Settings/Voices content polish
- Home Discover: long-press Smart Sidebar → Expand Features Menu explanation (locked 7-item contract; docs only)
- Speak: test/debug notice under Latest Clipboard Snapshot
- Settings: Privacy + About & Support expandable (Discover-style)
- Voices: expandable **Download Text-to-Speech (TTS) Engines** help links (Google Play + GitHub; sherpa-onnx = dev-only)
- versionName / versionCode **unchanged** (40)

### HomeUX-PureDark — official UX/UI color baseline
- Plan cards: Free **neutral**; Plus + Pro **highlighted** (shared visual language)
- Home Enable Smart Bubble: Light fill/text = Dark treatment; **Enable permission** button unchanged
- Themes locked: Light / Dark / Pure Dark (Pure Dark = Dark + `#000000` page background only)
- Homecolors.zip remains recoverable color reference; this checkpoint extends it — **not** an overwrite
- versionName / versionCode **unchanged** (40)

### Documentation re-audit (`docs-full-update-FullSource-2` / initial re-audit)
- Forensic pass on **agent entry path** (AGENTS → AI_CONTEXT → PROJECT_STATE → ARCHITECTURE…)
- **Expand Features Menu** corrected to locked 0.9.12 source order (Capture, STOP, Replay, Translate/Summarize placeholders, Hide, Open app)
- Removed OCR/Explain as **current** menu contracts from AI_CONTEXT + UX specs (kept as historical/future where appropriate)
- README + BUILD_FROM_ZERO aligned to 0.9.12 baseline (not Phase 1 RC wording)
- Product versionName/versionCode **unchanged** (docs-only)

### Prior docs-full-update
- ARCHITECTURE / PROJECT_STATE / STRUCTURE_MAP / Bubble / capture / state machines source-aligned

### Product source baseline
- versionCode **40** · Free Plan stable source (not Play-published)

### Non-claims
APK_BUILD / DEVICE_TEST not PASS by docs checkpoint alone.

---

## 0.9.11 (historical)
DockRestore, hit padding, expand menu lock, theme polish, Voices UX, DEV paid toggle.

## Earlier
0.9.5 chunker · 0.8.4 M1 focused capture · Phase 7 TTS architecture

---

## Historical appendix — migrated from WEB_REPORT/WEB_CHANGELOG.md

> **Migration (2026-11-30):** All web-phase changelog entries were moved here.  
> Folder `WEB_REPORT/` was **removed**. Do not recreate `WEB_CHANGELOG.md` or `WEB_CHECKPOINTS.md`.  
> Single changelog SOT: **`docs/CHANGELOG.md`**.

## 2026-09-08 — Phase 7 Corrective Build Fix (0.7.2-phase7-buildfix)

### Source
- AiProvider.kt: fixed broken string templates in translate/summarize/explain

### Build reproducibility
- gradlew + gradlew.bat + wrapper jar/properties (Gradle 8.9)
- gradle.properties memory: -Xmx2g -XX:MaxMetaspaceSize=512m
- BUILD.md, tools/check-build-env.sh

### Sandbox
- Full assembleDebug blocked by environment (I/O / RAM)
- Official APK build: Local Mac via ./gradlew


## 2026-09-08 — Phase 7 FGS Fix (0.7.3-phase7-fgs-fix)

- Fix ForegroundServiceDidNotStartInTimeException on app launch (targetSdk 35)
- FGS starts only for Preparing/Playing/Paused; Idle no longer calls startForegroundService
- onStartCommand always calls startForeground() immediately on FGS start path
- versionCode 10


## 2026-09-08 — 0.7.4-phase7-functional-fix
- Bubble: hide on cold start; context-driven visibility
- Long press: GestureDetector + expanded menu
- Providers: real Android TTS engine discovery; per-engine AndroidTtsSpeechProvider
- Voice UI: Available / Not installed statuses; versionCode 11


## 2026-09-08 — 0.7.5-phase7-tts-architecture
- Manifest <queries> for TTS_SERVICE
- Platform TTS discovery + OnInit await + ranked auto-select
- VoiceScreen diagnostics only
- Bubble IdleReady → Docked; docs SPEECH_ENGINE/VOICE_UX v0.2


## 2026-09-08 — 0.7.6-phase7-active-tts-provider
- Active master ON/OFF (persistent)
- Smart Bubble / Auto Speak independent toggles
- TTS Provider Auto vs Manual (discovered engines only)
- Probe-then-shutdown non-selected TTS; bind selected only
- Settings UI structure; Speak/Accessibility/MainActivity gates


## 2026-09-08 — 0.7.7-phase7-clipboard-sidebar
- ClipboardSessionMonitor (OnPrimaryClipChangedListener, dedupe, sensitive skip)
- Smart Sidebar edge strip (14dp × 112dp), flush dock
- SpeakScreen verticalScroll
- Wired to Active master + optional Auto Speak


## 2026-09-08 — 0.7.8-phase7-android16-clipboard-quickball
- Root cause: getPrimaryClip null without input focus (Android 10+/16)
- Notification-mediated capture when background read blocked
- Diagnostic CLIP_* logs (no content)
- Quick Ball half-retract EDGE_IDLE edge UX


## 2026-09-08 — 0.7.9-phase7-smartsidebar-clipboard-final
- TextCaptureEngine hybrid facade
- BubbleUiState EdgeIdle / Active / Expanded
- TEXT_CAPTURE + SMART_BUBBLE docs v0.2 (Android 16)

## 2026-09-08 — 0.7.9.1-clipboard-sidebar-runtime-fix
- SeeLessCapture mandatory logs + ensureClipboardMonitoring on resume
- Smart Sidebar 20×128dp vertical tab, no capsule/circle look
- SeeLessSidebar / SeeLessOverlay runtime class logs

## 2026-09-08 — 0.7.10-smartsidebar-quickball
- ActiveTextHolder.changes StateFlow → sidebar reacts to clipboard
- SmartSidebarOverlayManager replaces BubbleOverlayManager in app
- FEATURES/SMART_SIDEBAR.md state machine + logs

## 2026-09-08 — 0.7.10.1 source fix (shouldHide → isExpired)

- SmartBubbleController idle timeout uses isExpired()
- Adaptive validation: SOURCE PASS, PREBUILD ENV_UNAVAILABLE
- No Sandbox APK; Mac is APK gate
## 2026-09-08 — 0.7.10.1 shouldHide→isExpired
- SOURCE PASS; PREBUILD ENV_UNAVAILABLE; APK NOT_RUN

## 2026-09-10 — Docs alignment M1/M2 (no code feature work)
- AI_CONTEXT v0.5 Canonical Architecture Summary
- MASTER_PLAN major milestones M1/M2

## 2026-09-11 — Docs tree cleanup
- One map in AI_CONTEXT; removed STRUCTURE_MAP, CURRENT_TASK, PLAYBACK_STATE


## 2026-09-11 — 0.8.3 TOUCH-DIAGNOSTIC-FULL package
- Full source ZIP with log-only touch instrumentation
- gradlew included; M1 NOT DONE

## 2026-09-11 — 0.9.4 docs alignment
- AutoSpeak best-effort closed; Share/ProcessText PASS documented
- No code change in this pass

### Historical checkpoint note (migrated from former WEB_CHECKPOINTS.md)

**Checkpoint:** SeeLess-AI-Speech-0.9.11-dev-NavLayer-BubbleSidebarAppearance.zip  
**Version:** 0.9.11-dev / 35  

Design principles applied (not Liquid Glass clone):
- Floating tab as one navigation layer above continuous page background (iOS 26 / HyperOS consistency intent)
- No opaque bottom slab under nav

