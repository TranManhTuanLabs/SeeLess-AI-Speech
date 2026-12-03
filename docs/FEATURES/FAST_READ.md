# Fast Read (RSVP) — feature doc

**Status:** merged to main (PR #1, `7b3c9dd`, 2026-12-01); improvements in progress on branch `feature/lite-overlay-improvements`.
**Owner decisions:** Manh (frame approved 2026-12-01; "cho thêm 2 style hiện có vào luôn", test build next morning).
**Related:** `docs/FEATURES/READER_SPEC.md` (button/flows/speaker/style spec) · `docs/TASK_QUEUE.md` (Fast Read section) · `docs/PROJECT_STATE.md` (branch work) · `CHANGELOG.md` · `docs/STATE_MACHINE/SPEECH_SESSION_STATE.md` · `docs/CONTRACTS/PLAYBACK_CONTROLLER.md` · `docs/GIT-CI-BUILD-SETUP.md` (branch CI).

---

## 1. What it is

Fast Read reads the captured text aloud **and** shows it word-by-word (RSVP)
so the user can listen or read. One shared RSVP engine drives two surfaces:

- **Read Lite** (Lite overlay) — floating panel over other apps (e.g.
  Facebook), opened from the Smart Bubble when the mode is Fast Read.
  Never opens the main app.
- **Read Full** (Read tab) — full reader in the main app (bottom bar, left
  of Speak).

## 2. Decisions (Manh)

- **One shared mode setting** (`speak` / `fast_read`): a control in Settings
  (Core toggles card) and the first row of the Smart Bubble expand menu is a
  shortcut into the same setting — change it in either place, both remember.
- **Lite panel:** centred floating panel (not full-screen), topbar + bottom
  bar for controls, X at top-right stops reading + exits. Reading finished →
  congratulations + confetti in the panel for ~3 s, then auto-hide Lite
  only, keep the Smart Bubble (round #6 — was an immediate hide). The
  topbar also has an open-main-app button left of the Settings gear
  (round #6): it opens the main app straight to the Read tab and closes Lite.
- **Gestures (middle of the screen) — continuous zoom, one shared
  pointer loop** (`ReaderContent.kt`, same on Lite + Full; full detail in
  `docs/FEATURES/READER_SPEC.md` §6): tap selects (Focus 1 centre tap:
  the current line; Focus 2 / Basic 2 paused: a word; Basic 1: a line —
  highlight + orange bar at its left start for lines; play starts from
  the selection); pinch (two fingers, playing or paused, both styles)
  changes font size live by finger-span ratio; while reading in Focus,
  swipe up/down changes font size **continuously** on the same scaling
  path as pinch — the size follows the drag distance live (25px ≈ 1sp,
  no discrete jump; **up = bigger, down = smaller**); paused Focus 1:
  the same swipe starting on the centred chunk (round #5) — a swipe
  starting on the around-text scrolls it instead; horizontal drag
  **scrubs** (round #4, the only horizontal swipe — the old sentence-jump
  swipe is gone): the pointer steps with the finger (Focus ~1 word per
  10px, Basic 1 line per 50dp; drag right = forward — reversed round #5),
  the voice pauses during the drag, the
  control row shows the process bar, and release resumes only if it was
  playing. Tap vs swipe splits at a **48dp** threshold, then the axis
  locks so one drag never changes both font and scrub position. When
  paused, vertical drags scroll the text (Basic list scroll is locked
  while playing, pinch still works) — except the Focus 1 chunk drag
  above. Every gesture path goes through
  one clamp, **14–72sp** (default 28sp), in the shared settings store,
  so Lite and Full always show the same size. The old discrete ±8sp
  swipe step is gone (round #2). The panel is dragged **only by its
  topbar**, so drag never fights reading gestures.
- **Settings panel (shared, Lite + Read Full):** the gear in the topbar
  swaps the reader for a settings-only panel (speed, Focus font size,
  Context size, chunk size, style, sound, around-text); the reader hides
  entirely and is not interactable while settings show. One shared component
  (`ui.read.ReaderSettingsPanel`) and one shared settings set — the two
  surfaces only lay it out differently if needed. Strings are English
  (Vietnamese comes with the app language). Later: two shells, translate
  left, read right (read default) — the translate panel is deferred, no
  backend yet.
- **Around text:** a settings toggle ("Show surrounding text"), not a new
  style — while paused in Focus it shows the words around the current
  slide (±150 words, Focus 2) with the slide highlighted; Focus 1 paused
  shows the whole document around the slide, like a paper page (round
  #5 — was capped at 20 words each side, which showed as 4–5 lines);
  while playing in Focus it shows the words around the slide above and
  below the centred chunk (≤20 words each side, 3 lines each side —
  Focus 1 was 2, round #5). Around-text size is a % of the focus size
  (round #6, Mac-style "Context size", default 40%, options
  25/30/35/40/50/60/75/100 — replaces focus−8sp); the toggle defaults
  to ON (round #6, was off). The store is in-memory only, so the
  default applies on every launch.
- **Lite speaker:** the Lite overlay resolves the speech provider lazily
  at speak time (supplier, not the startup instance) — the startup
  provider has an empty resolver, so Lite was silent while the words
  advanced on the WPM timer.
- **Expand-menu Capture row follows the toggle at once** (Manh
  2026-12-01): tapping "Use Bubble For" flips the mode and the Capture
  row's label AND action update immediately in the open menu — no 2nd
  menu open. The mode name in the toggle row is orange + underlined.
  Labels (round #2, shorter): "Speak From Clipboard" / "Read From
  Clipboard" (was "Capture Clipboard to Speak/Read").
- **Smart Sidebar auto-tuck** (Manh 2026-12-01): 3s after the last touch,
  the sidebar tucks back to a half-peek at the edge (still visible +
  tappable). This is a tuck, NOT a hide — the 8-minute auto-hide is
  deleted (`IdleReadyTimeout` removed, not just disabled). Closing the
  expand menu also schedules the 3s tuck (a system-driven dismiss used to
  leave the bubble popped out forever — stale `menuPopup` reference;
  fixed round #2).
- **Four styles** (round #4 — was two): **Focus 1** (new: paused shows
  the playing layout, around-text shown fully like a paper page),
  **Focus 2** (the old RSVP Focus, renamed: paused shows the full
  content, tap selects a word, around-text 3 lines each side while
  playing), **Basic 1** (the old Basic Reading, renamed: tap selects a
  line), **Basic 2** (new: tap selects a word). Default **Focus 2**.
  The display label is Focus; "RSVP" stays the engine name in code and
  docs. The style chip cycles Focus 1 → Focus 2 → Basic 1 → Basic 2.
  Focus 1 paused keeps the focus line centred between the two
  around-texts while scrubbing (round #6 — the `FocusWithContext`
  column scrolls to follow the chunk as the word changes).
- **Word tap + selection menu** (round #6 menu, round C selection;
  round #5's fix was at the wrong layer): tap a word selects it
  (highlighted; Play starts from it); long-press + drag selects a
  passage and opens the app's own menu, drawn via a custom
  `TextToolbar` (`ReaderTextToolbar` + `ReaderSelectionMenuHost`) — the
  system floating menu never appears here, for two platform reasons
  (traced in real code + AOSP/Compose source 2026-12-02): the Lite
  overlay window has no `DecorView`, so
  `ViewRootImpl.startActionModeForChild()` always returns null; and
  Compose's `AndroidTextToolbar.showMenu` only wires Copy/Paste/Cut/
  Select All and never receives the selected text, so it cannot add
  Translate. Both menus: icons only — Translate, Copy, Select All, ⋮
  opening Share + Search the web (icon + text). Select All selects the
  whole passage in one tap. Translate opens Google
  Translate's floating panel with the selected text (tapped word, else
  copy → read the clipboard → open panel, target Vietnamese) — an
  `ACTION_PROCESS_TEXT` intent (`EXTRA_PROCESS_TEXT` + readonly) whose
  activity is resolved at runtime via `queryIntentActivities` (the
  `com.google.android.apps.translate` entry, pinned with
  `setClassName`, so no app chooser); when the Translate app is absent,
  the web URL opens instead. In Lite, Translate hides the panel again
  (Manh 2026-12-03, live test on Build #123 proved the dialog-style
  popup IS covered by the overlay panel — the 2026-12-03 "panel stays
  visible" try is reverted): the hide only pauses, so the panel comes
  back by itself after 6 s at the same word, still paused, and Play
  resumes from there; a bubble tap with the same text resumes the
  paused panel, new text loads fresh. Why the hide + timer is forced
  (technical limitation, Manh 2026-12-03): the Lite panel is a
  `TYPE_APPLICATION_OVERLAY` window, which always sits above normal app
  windows, while the Translate popup is a dialog-themed normal Activity
  — so it opens UNDER the panel and can never float above it. That is
  why Translate must hide the panel instead of leaving it visible, and
  why the panel can only come back by timer + bubble tap: Android gives
  no reliable signal for when the user closes the Translate popup
  (detecting the close with a trampoline activity was considered and
  rejected — fragile across Android versions and OEMs). The 6 s is a
  heuristic, not a guarantee: it covers a quick lookup + closing
  Translate first; if the user stays in Translate longer than 6 s, the
  panel still returns while the popup is open, and translating a second
  word then sends the new text to a popup still holding the old text
  (Translate does not take the new word). Follow-up 2026-12-03: the
  text-loss bug is in BOTH Lite and Full (the Translate app opens empty
  in both — the web URL's `?text=` is a browser-SPA parameter the app
  does not read; see the research report
  `research_notes/google-translate-floating-panel-triggers-20261202-2235`).
  An earlier implementation targeted the popup activity by its
  hard-coded class (`copydrop.CopyDropActivity` + internal `key_*`
  extras, textfairy) — replaced before live test by the runtime-resolved
  approach above, per Manh's decision: no hard-coded class, no
  `ACTION_TRANSLATE`, no internal extras.
- **Dictionary links** (2026-12-03, Manh — try both paths, commit 1 is
  Custom Tab): a row of Oxford / Cambridge / Google / YouGlish /
  Cambridge Vi appears when the user selects text, in both Full (Read
  tab, next to the share area) and Lite (panel, above the controls);
  lookup word = the selected word (drag selection first, else the tapped
  word; multi-word → first word). Hidden while the celebration shows the
  social share row. Links copied verbatim from the Mac repo's built-in
  defaults (`DictionaryLink.swift`); tapping one opens a Chrome Custom
  Tab (`CustomTabsIntent.launchUrl`, pinned via `CustomTabsClient.getPackageName`),
  fallback default browser. Settings has a "Mở từ điển bằng" chooser
  (Custom Tab / WebView, persisted, default Custom Tab); WebView arrives
  in a separate commit 2. URL building is unit-tested; opening a Custom
  Tab is live-test only.
- **Celebration on finish** (round #6, Mac §14.5): when a read finishes,
  Full shows "Congratulations! You just read X words in Y minutes, Z
  seconds!" + birthday party-popper confetti 🎉🎊 shooting up + a share
  row (Facebook, Threads, X, Reddit, LinkedIn, Mail — each opens its
  share URL with the stats text + the SeeLess repo link), above the
  progress bar, with the real word count + elapsed time (tracked in
  `ReaderViewModel` from first play to finish). Lite shows the same
  congratulations + confetti + share row in the panel for ~3 s, then
  exits. The share row is hand-drawn icons (Mac design): a bold letter
  in a 28dp colored circle per platform — Facebook "f" on #1778F2,
  Threads "@" adaptive, X "X" adaptive, Reddit "R" on #FF4500,
  LinkedIn "in" on #0A66C2, Mail envelope on a faint circle; same tap
  behavior, no asset, no dependency. Confetti is hand-drawn on Canvas
  (`CelebrationAnimation` in `ReaderCelebrationUi.kt`): one 3 s upward
  burst — gold 5-point stars ~15%, streamers ~18%, circles/rectangles;
  particles rotate, fall with gravity, fade out (Mac recipe). No
  dependency, no asset file — Lottie was dropped 2026-12-03 (confirmed
  CI trigger, Builds #83/#84/#93), see CHANGELOG.
- **Scrub** (round #4; direction reversed round #5): see the Gestures bullet above.
- **Speak-skip bug fixed** (round #4): Basic skipped whole sentences
  when a phrase's `speak()` failed — the old timer fallback advanced a
  whole line. Now a failed phrase is retried once, then the player steps
  exactly one phrase (never a line); stale TTS callbacks
  (`onStop`/`onError`/`onRangeStart`) are fenced by utteranceId so a
  previous utterance cannot kill the current phrase; and one voice works
  both ways — Speak starting pauses the reader
  (`SeeLessApp.pauseReaders()`), where before only reader-start stopped
  Speak.
- **Tap in Fast Read mode reads aloud at once** (Manh 2026-12-01): Lite
  opens and auto-plays, parity with Speak (tap speaks at once) — honouring
  the stored Reader speaker value (round #3: OFF = silent WPM pacing, ON
  = voice; auto-play never forces the speaker on). The Read tab "Open Lite
  overlay" icon still opens paused.
- **Expand-menu Capture row does the opposite of the tap mode** (Manh
  2026-12-01): Speak mode → the row does Fast Read, Fast Read mode → the
  row does Speak; the row's label always names the action it will do.
- **No per-word highlight on another app's own text** (Android has no API
  for word positions in another app) and **no block highlight** (no value
  like a sentence/cluster — dropped by Manh). Word highlight only inside
  SeeLess's own panel (its own copy of the text).
- **Names (round #2):** in-app is **Read Full**, overlay is **Read Lite**
  (Lite panel). The bottom-bar tab stays **Read**.
- **Shared speed (round #2):** ONE speed setting for Lite + Full, default
  **236 WPM** (range 50–2000). Speed chip at the left end of the control
  row; tap swaps the whole row for a slider — the number updates live
  while dragging, release commits at the release position and the controls
  return at once (no extra tap); tapping the number (or the reading area)
  dismisses without changing the value. Settings-panel sliders show the
  live dragging value.
- **Shared Reader speaker (round #2):** ONE speaker on/off value for
  Reader across Lite + Full. NOT shared with Speak — Speak's speaker is a
  separate value.
- **Control row order (round #2):** [Speed chip][Style chip][Play]
  [Speaker] — Play and the Style picker swapped positions. Read tab top
  buttons are icon-only (Reload, Open Lite, gear).
- **System Back exits Lite (round #2):** Back (and swipe back) hides the
  Lite panel like X, from the reader and from its settings. Home does NOT
  (no reliable system signal — see §3).
- **Pre-release file name:** `SeeLess-AI-Speech-<run>.apk`
  (tag `v<version>-<run>`, no "preview" in the tag — the run number
  marks it a preview, like Windows `v0.1.4.<run>`); saved builds use
  tag `v<version>-<run>-saved` (kept, never deleted by cleanup);
  release keeps `SeeLess-AI-Speech-<version>.apk`.

## 3. Architecture

- **New module `:reader`** (`android/reader/`, package
  `com.seeless.ai.speech.reader`): pure RSVP logic, no UI.
  - `RsvpEngine` — tokenizer (words = runs of non-whitespace, punctuation
    attached), slides (1–6 words, break early at sentence/paragraph end),
    phrases (≤20 words, end at sentence/clause/paragraph end), lines (≤12
    words), sentences; delay `Σ 60000/WPM × (1+extras) − 30ms`, floor 50ms;
    ORP pivot `floor(n/2)` / char `length/2`, orange `#F6861F`.
  - `TokenIndexMap` — slides/phrases/lines/sentences partition the words
    exactly once, in order; lookups by binary search; word char spans map
    `onRangeStart` offsets back to word indices.
  - `WordPlayer` — one shared `currentWordIndex`, two drivers: WPM timer
    (visual/silent) and audio (phrase-by-phrase speech via `SpeechProvider`,
    word sync via `TextToSpeech.onRangeStart` when the engine fires it,
    phrase advance otherwise). Pause keeps the pointer; resume re-speaks the
    phrase containing the current word. Two deltas from the design note:
    `speechEnded`/`rangeStarts` carry the caller-owned utteranceId so stale
    callbacks are dropped, and `speak()` takes the WPM-mapped rate plus that
    id (no generation counter — job cancellation + id check instead).
    Round #4: `onStop`/`onError` are fenced by utteranceId too, and a
    failed phrase is retried once, then the player steps exactly one
    phrase (never a whole line) — the old timer fallback skipped a whole
    line in Basic, which is how sentences were skipped.
- **Reuse (do not rebuild):** `SpeechProvider`, `AndroidTtsSpeechProvider`,
  `TtsTextChunker`, `PlaybackController`. Reader pause bypasses
  `PlaybackController` (its pause is stop + replay-from-start); the reader
  only notifies it for the one-voice rule.
- **Constants (mac RSVP baseline):** WPM default 236, min 50, max 2000;
  chunk 1–6 (default 1); context ±150 words on pause.
- **Port source:** TransPeek-Windows `feature/wordplayer-tokenize`
  (`TokenIndexMap` / `WordPlayer` / `RsvpEngine`, steps 1–5) + SwiftRead
  report patterns only (MAX_WPM 450, chunk 1–6, 1 interface + 2 drivers,
  shared `currentTokenIdx`). No APK code copied.
- **Lite overlay lifecycle (crash fix 2026-12-01):** the `ComposeView`
  lives in a `WindowManager` overlay window with no Activity, so Compose
  finds no `LifecycleOwner` and crashes at attach
  (`ViewTreeLifecycleOwner not found`). `LiteReaderOverlayManager`
  attaches a manager-owned `OverlayLifecycleOwner` (Lifecycle +
  ViewModelStore + SavedStateRegistry owners) before `addView` and
  tears it down in `hide()`. Bubble overlays are plain Views and need
  no owner.
- **Lite window focus + system Back (round #2):** the overlay window no
  longer sets `FLAG_NOT_FOCUSABLE` — it takes input focus so `KEYCODE_BACK`
  reaches the root `ComposeView` (`OnKeyListener` + `requestFocus()`),
  and Back hides the panel like X. The app under the panel is not paused
  and keeps running; tapping outside returns focus to it
  (`FLAG_NOT_TOUCH_MODAL`). **Home is not implemented:** there is no
  reliable system signal — the `ACTION_CLOSE_SYSTEM_DIALOGS` broadcast is
  deprecated since Android 12, and losing window focus cannot tell Home
  apart from tapping the app under the panel. The only reliable signals
  need user opt-in: AccessibilityService window-state events (the app's
  `SeeLessAccessibilityService` is a stub: no event types, empty handler)
  or UsageStats polling.
- **One shared settings store (round #2):** `ReaderSettingsStore` (one
  `MutableStateFlow<ReaderSettings>`, held by `SeeLessApp`) feeds both
  surfaces' `ReaderViewModel`s — speed, font size, chunk size, style,
  around-text and the Reader speaker on/off are the same value on both
  sides. `speechEnabled` lives in `ReaderSettings` (Reader only, not
  Speak's speaker); each ViewModel forwards store changes to its own
  player, and writes the player at once locally plus the store. Settings
  are in-memory only (no persistence). `RsvpEngine.DEFAULT_WPM` is 236.
- **Custom selection menu (round #6 menu, round C selection):** `ui.read.ReaderSelectionMenu`
  (`ReaderTextToolbar` implements `TextToolbar`; `ReaderSelectionMenuHost`
  renders the menu as a `Popup` above the selection, positioned from the
  `showMenu` rect in root-view coords). The toolbar is provided via
  `CompositionLocalProvider(LocalTextToolbar ...)` above `ReaderContent`
  on each surface (Lite: manager-owned toolbar; Full: remembered in
  `ReadScreen`). The selection itself is the reader's own (round C):
  long-press + drag tracked in `WordSelectableText`, the text captured
  while alive — no `SelectionContainer`, no clipboard readback. Actions
  resolve the text as the captured drag selection first, else the tapped
  word → act (Translate: Google Translate floating panel via
  `ACTION_PROCESS_TEXT`, target Vietnamese; Share: system sheet; Web
  search: Google search).
  Tests: `ReaderSelectionMenuTest` (toolbar state + action wiring +
  URL helpers, no Context needed — intents/clipboard are injected
  lambdas).
- **Celebration (round #6):** `ReaderCelebration.kt` (`:reader`, pure:
  `completionText` / `shareText` / `elapsedNaturalText` / `shareUrl` +
  `SharePlatform`, Mac formats, SeeLess name + repo link) +
  `ReaderCelebrationUi.kt` (`:app`: `CelebrationAnimation` (hand-drawn
  Canvas burst, 1 play), `CompletionBlock`, `ShareRow`,
  `CelebrationOverlay`). `ReaderViewModel` tracks the elapsed wall-clock
  seconds from first play to `player.finished` (`elapsedSeconds` in
  `ReaderUiState`, null until finished; reset on replay / tap-after-finish
  / reload / stop) via an injectable clock (default
  `System.currentTimeMillis`). Full: completion block between the content
  and the controls + confetti overlaying the whole tab. Lite: overlay in
  the panel + 6 s delayed exit (`LaunchedEffect` → `onClose()`); the
  manager no longer hides on `finished` (the panel owns the delay).
- **Lite speech chaining (round #2 fix):** `WordPlayer` latches
  `speechActive` per play session (reset only on load/pause/finish and on
  speech-disable) so `speechStarting` fires once per session, not once
  per phrase; `SpeechProvider` forwards `onStop` (`SpeakListener.onStop`,
  default no-op) so a stopped utterance completes the pending `speak()`
  instead of hanging it. Before the fix, every phrase re-emitted
  `speechStarting`, the one-voice hook stopped the provider mid-chain,
  and the next phrase never completed — Lite froze after the first
  sentence. In-app was already correct.

### Reader concepts — one engine, two surfaces

Settled names (use these everywhere — code, docs, UI):

| Concept | Meaning |
|---------|---------|
| **Read Full** | The in-app reader (`ReadScreen`, Read tab). |
| **Read Lite** | The overlay reader (Lite panel over other apps). |
| **Focus 1 / Focus 2 / Basic 1 / Basic 2** (round #4) | Four styles, two families. Focus 1: paused shows the playing layout with around-text fully (the whole document, round #5), playing around-text 3 lines each side (was 2, round #5). Focus 2 (default, the old RSVP Focus renamed): paused shows the full content, tap selects a word, around-text 3 lines each side while playing. Basic 1 (the old Basic Reading renamed): tap selects a line. Basic 2: tap selects a word. Display label is Focus; "RSVP" stays the engine name. |
| **Speed / WPM** | Words per minute, 50–2000, default **236**. One shared value for Lite + Full; chip at the left end of the control row swaps the row for a slider (live number, commit on release). |
| **Font size** | 14–72sp. Pinch (both styles, playing + paused) and continuous vertical swipe while playing (same scaling path, 25px ≈ 1sp); paused Focus 1 swipe on the centred chunk also resizes (round #5); other paused swipes scroll. **Context size** (round #6): around-text size as a % of the focus size, Mac options 25/30/35/40/50/60/75/100, default 40% — replaces focus−8sp. |
| **Around-text** | "Show surrounding text" toggle: paused Focus 2 shows ±150 words around the slide, paused Focus 1 the whole document (round #5); playing Focus shows ≤20 words above/below the chunk, 3 lines each side. Size = focus × ratio (round #6); the toggle defaults to ON (round #6, was off). |
| **Tap to select** | Tap a line (Basic 1) or the centre (Focus 1) selects it — highlight + orange bar, play starts from its first word. Tap a word (Basic 2, Focus 2 paused) selects it — play starts from it; long-press opens the app's own menu (round #6: custom `TextToolbar` —
icons only in both — Translate, Copy, Select All; ⋮ → Share / Search the web
with icon + text in both). Round #5's detector fix was at the wrong layer — the system menu never appears (no DecorView in the overlay window; Compose's toolbar has no Translate). |
| **Completion** | Reading finishes → Full: congratulations + confetti (hand-drawn Canvas, 1 play) + share row above the progress bar; Lite: congratulations + confetti + share row in the panel ~3 s, then auto-hide (bubble stays). Share row is hand-drawn icons (Mac design): bold letter in a 28dp circle per platform. Real word count + elapsed seconds (ViewModel clock from first play to finish). |
| **Scrub** | Horizontal drag (all styles, playing or paused): the pointer steps with the finger (Focus ~1 word per 10px, Basic 1 line per 50dp; drag right = forward — reversed round #5, was drag left), voice pauses during the drag, the control row shows the process bar, release resumes only if it was playing. |
| **Reader speaker** | One shared on/off for Reader across Lite + Full; NOT Speak's speaker. Default OFF, in-memory only. Style switch never changes it and auto-play never forces it on (round #3). Full spec: `docs/FEATURES/READER_SPEC.md` §4. |
| **Lite panel theme** | The Lite panel's current theme is the settled design (do not keep revising it as a draft). It already follows the app theme (System/Light/Dark): the panel is wrapped in `SeeLessTheme` and uses `MaterialTheme.colorScheme` colors — Manh observed it changing with dark/light live (2026-12-02). No separate light-theme work needed. |

One engine drives both surfaces: `:reader` (`RsvpEngine` +
`TokenIndexMap` + `WordPlayer`) is pure Kotlin with no Android APIs; each
surface owns a `ReaderViewModel` over the same `ReaderSettingsStore`, and
the content (`ReaderContent`), controls (`ReaderControls`) and settings
panel (`ReaderSettingsPanel`) are shared composables — the surfaces differ
only in layout (Lite compact, Full shows all).

## 4. Progress (per step, one commit each)

| Step | Commit | What landed |
|------|--------|-------------|
| 1. CI trigger | `ci: run Tests + Build on feature/** branches, branch artifact gets -branch suffix` | `test.yml`/`build.yml` run on `main` + `feature/**`; branch artifact `SeeLess-Android-<run>-branch` |
| 2. Reader core | `feat(reader): add RSVP engine core (tokenizer, TokenIndexMap, pacing, ORP)` | `:reader` module + `RsvpEngine` + `TokenIndexMap` + this doc |
| 3. WordPlayer | `feat(reader): add WordPlayer with timer and speech drivers` | `WordPlayer` + clock/speaker contracts + timer + `SpeechProvider` speaker adapter |
| 4. Provider range | `feat(tts): forward TextToSpeech.onRangeStart to SpeakListener` | Forward `TextToSpeech.onRangeStart` in `AndroidTtsSpeechProvider` |
| 5. Settings mode | `feat(settings): add Smart Bubble For mode setting (Speak / Fast Read)` | `bubbleMode` pref + Settings control |
| 6. Lite overlay | `feat(reader): add ReaderViewModel + Lite overlay panel (2 styles, gestures)` | `ReaderViewModel` + Lite panel (topbar/bottom bar, 2 styles, gestures) |
| 7. Read tab | `feat(read): add Read tab with full reader (shared content + controls)` | Read tab + `ReadScreen` (Full reader) |
| 8. Tests | `test(reader): add unit tests for engine, token map and player` | Unit tests for `:reader` |
| 9. Bubble wiring | `feat(bubble): wire Fast Read tap + menu mode toggle to Lite overlay` | Tap branches on `bubbleMode`; Fast Read tap captures via the focused activity (`EXTRA_OPEN_LITE_READER`) and opens Lite — no Speak, no main app; menu toggle row first, label flips in place, menu closes after ~2s; same `bubbleMode` setting as Settings |
| 10. Tap-to-read + inverted Capture | `feat(reader): tap-to-read auto-play + inverted Capture menu row` | Fast Read tap auto-plays with speech on (`show(..., autoPlay)`); menu Capture row does the opposite of the tap mode, label names the action |
| 11. Lite crash fix | `fix(reader): attach a manager-owned lifecycle to the Lite overlay ComposeView` | `OverlayLifecycleOwner` (Lifecycle + ViewModelStore + SavedStateRegistry owners) attached before `addView`, torn down in `hide()` — fixes the `ViewTreeLifecycleOwner not found` crash on open (logcat, 5 identical crashes 2026-12-01). Follow-up: the `ViewTree*` classes live in the `-android` artifacts (`lifecycle-runtime-android` / `lifecycle-viewmodel-android`) — the plain 2.8.7 artifacts are empty KMP shells, so `:app` depends on the `-android` ones directly. Follow-up: DIAG-CP (Tests #31) proved the resolved graph already contains all of them (87 components) — the fault is artifact/variant selection, not a missing dependency; `:app` now substitutes the facade modules with the `-android` artifacts for every path (direct + transitive) and the DIAG-CP hook is removed. Follow-up: Tests #32 + Build #33 still red with the same 6 errors on the substitution — 4 dependency approaches failed identically, so the cause is not the declarations; Gradle wrapper upgraded 8.9 -> 8.10.2 (newest fitting AGP 8.7.2 + Kotlin 2.0.21; Gradle 9.x needs AGP 9.x + Kotlin 2.2+). Follow-up: Tests #33 + Build #34 still red with the same 6 errors on Gradle 8.10.2 (log-verified) — toolchain theory dead; a temporary DIAG-FILES hook now prints the real artifact FILES on `:app`'s compile classpath (plus a zip check for the three `ViewTree*` classes), to be removed in the fix commit. Follow-up: Tests #34 (run 46616174124) red at script compilation — the first DIAG-FILES hook broke the build script itself (`artifactView` wrong receiver + `ZipFile` without an import); replaced with the simplest version (`configurations.getByName("debugCompileClasspath").files` + zip check with a proper `import` at the top), fully try/catch-guarded. Follow-up: Tests #35 (run 46620794505) — the simple `.files` resolution failed with `Could not resolve all files for configuration ':app:debugCompileClasspath'` (variant ambiguity, per official Gradle docs); hook v3 now uses the documented lenient artifactView (`isLenient = true` in Kotlin DSL). Follow-up: Tests #36 DIAG-FILES v3 verdict — the `-android` artifacts ARE on the compile classpath (47 files) and the zip check confirmed the three `ViewTree*` classes ARE in them, yet the compiler still cannot see them, so no dependency declaration will fix this. Workaround (flagged plainly): `LiteReaderOverlayManager` now calls the three `ViewTree*.set` methods via reflection (`Class.forName` + 2-parameter `set`, try/catch-guarded and logged); runtime is fine since the classes are in the APK. DIAG-FILES hook removed. Follow-up: Build #38 green (reflection compiled, 6 errors gone) but Tests #37 (run 46625036649) failed on exactly 2 `OverlayLifecycleOwnerTest` tests — the constructor throws because `LifecycleRegistry` needs a main thread and `Looper` is a stub on JVM unit tests. Fix (test-only): `InstantTaskExecutorRule` from `androidx.arch.core:core-testing:2.2.0` (`testImplementation` only). |
| 12. Lite improvements | 6 commits, branch `feature/lite-overlay-improvements` | Speaker resolves the live provider lazily (Lite was silent); tap selects a line (highlight + orange bar, play from its first word); unified centre gestures (pinch zoom, swipe font 8sp); settings-only panel (gear) + around-text toggle; Capture row label + action follow the mode toggle at once, renamed to "Capture Clipboard to Speak"; sidebar auto-tuck after 4s idle (tuck, not hide). Speed/process slider NOT done (deferred by Manh); translate panel NOT done (no backend). |
| 13. Lite improvements round #2 | 10 implementation commits, branch `feature/lite-overlay-improvements` (`b41e26e` `cbe58af` `b11902e` `98a4455` `d37b74e` `84058bb` `aef39c1` `cc08c73` `674d4bf` `10a806f`); follow-ups: onStop fix `453e69e`, replay fix `82cf75c`, arch-docs sync `8404274`/`c271f5c`/`9a63777`, round #2 docs `e69b740` | Pinch zoom works in Basic (gesture loop takes the down event unconsumed); RSVP swipe font continuous (same path as pinch); around-text while playing in Focus (≤20 words each side); Lite chains past the first phrase (`speechStarting` once per session, `onStop` forwarded); one shared settings store (default WPM 236) + shared Reader speaker; speed chip swaps the control row for a slider (live number, commit on release) and Play/Style swapped; English settings strings; names Read Full / Read Lite; icon-only top buttons; menu dismiss (outside tap / bubble tap) clears `menuPopup` so the 4s tuck runs; system Back exits Lite (focusable window); Read Full gear opens the shared settings panel; shorter bubble labels ("Use Bubble For:", "Speak/Read From Clipboard"). Home exits Lite NOT done (no reliable signal). |
| 14. Lite improvements round #3 | 7 commits (6 code + 1 docs), branch `feature/lite-overlay-improvements` | Sidebar auto-tuck 4s → 3s; Read tab (Full only) uses explicit theme colors so RSVP Focus text + icons stay readable in dark mode (Lite untouched — it already followed the theme via `SeeLessTheme`, no fix needed); bubble tap no longer forces the speaker on — Lite auto-plays honoring the stored speaker value (OFF = silent WPM pacing, ON = voice); style switch no longer mutes the speaker; font size max 48sp → 72sp (min 14sp, default 28sp); Active text moved into the Read tab top row, 1 line with ellipsis (no "ActiveText: " prefix, no manual 80-char cut). Lite light theme: no separate task — corrected 2026-12-02: Lite already followed the app theme, Manh saw it live. |
| 15. Round #4: 4 styles + scrub + speak-skip fix | 13 commits (12 code + 1 docs), branch `feature/lite-overlay-improvements` — bug fix `8a6aa79` `62fb256` `37b9591` `9b71cc1` `b52a1b7` + test fix `ba3f0aa`; styles `c3a2a55` `6f845c9` `de7f467` `af994da`; scrub `7532c64` `5ded7dc` | Four styles (Focus 1/2, Basic 1/2; display label Focus, RSVP stays the engine name); word tap + long-press system menu (Focus 2 paused, Basic 2); Focus 1 paused like playing with around-text fully, Focus 2 around 3 lines; horizontal-drag scrub (live steps, process bar, release resumes only if it was playing; sentence-jump swipe gone); speak-skip race fixed (utteranceId fencing, retry phrase once then step one phrase, one-voice both ways); stale KDoc fixed. |
| 16. Round #5: reversed scrub + Focus 1 pause/play + Focus 2 menu | 6 commits (5 code + 1 docs), branch `feature/lite-overlay-improvements` — scrub direction `c0b024f`; Focus 1 playing 3 lines `86ed5b3`; Focus 1 paused whole document `1eb9314`; paused chunk font swipe `0850029`; tap detector `c08d7d0` | Scrub direction reversed (drag right = forward, was drag left — live test); Focus 1 playing around-text 2 → 3 lines; Focus 1 paused around-text is the whole document (was capped at 20 words/side, which showed as 4–5 lines) + vertical drag on the centred chunk resizes the font (a drag starting on the around-text scrolls it); Focus 2 long-press menu fixed (the word tap detector no longer consumes the press, so the system menu shows). |
| 17. Round #6: custom menus + Context size + celebration | 12 commits (11 code + 1 docs), branch `feature/lite-overlay-improvements` — contextSizeRatio `9eb6181`; Context size slider `923203e`; showContext default `eedee4f`; Focus 1 centring `859501d`; open-main-app `6058133`; Lite menu `5117cb7`; Full menu `3820bee`; Lottie dep + asset `cf0e29e`; celebration text + elapsed `52c322e`; Full celebration UI `0f3f349`; Lite celebration UI `79fa837` | "Focus font size" + "Context size" slider (Mac % of focus, default 40%, options 25/30/35/40/50/60/75/100; replaces focus−8sp); showContext default off → on (in-memory store, applies every launch); Focus 1 paused keeps the focus line centred while scrubbing (column scrolls to follow the chunk); Lite topbar open-main-app button left of Settings; custom selection menus (Lite: Translate + Copy icons; Full: Translate + Copy + ⋮ → Share / Search the web; no Select All) — the system menu never appears (overlay window has no DecorView; Compose's toolbar has no Translate), so the app draws its own via a custom TextToolbar; celebration on finish (Full: congratulations + Lottie confetti + 6-platform share row above the progress bar; Lite: congratulations + confetti ~3 s, then exit) with real word count + elapsed time. **Sửa 2026-12-03:** Lottie dropped — celebration is now hand-drawn Canvas (`CelebrationAnimation`: gold stars ~15%, streamers ~18%, circles/rects, 3 s, gravity + fade); `lottie-compose` + `res/raw/confetti.json` removed (Lottie confirmed as the CI lifecycle trigger, Builds #83/#84/#93). |

## 5. Non-goals

- Per-word or block highlight on another app's text.
- Cloud TTS (Azure timepoints) — later driver swap behind the same
  `WordPlayerSpeaker` interface, not this branch.
- Changing `PlaybackController`'s session state machine.
- Re-enabling or reusing the deleted `IdleReadyTimeout` auto-hide timer.

## 6. Verification

- No Android SDK on the build machine — **CI is the only build check**
  (`Tests` + `Build` on every push to the branch).
- Device checks still owed after CI green: `onRangeStart` per engine
  (Google TTS vs others), gesture feel, Lite panel over Facebook on a
  weak-RAM device, WPM→speech-rate calibration by listening.
- Bubble wiring (step 9) device checks: tap in Fast Read mode over
  Facebook (Lite opens, Facebook keeps its place, no Speak), menu toggle
  row label flips in place and the menu closes after ~2s, toggle and
  Settings stay in sync.
- Tap-to-read (step 10) device checks: Fast Read tap reads aloud at once
  (no extra tap); Read tab "Open Lite overlay" still opens paused; menu
  Capture row in Speak mode opens Lite and reads aloud, in Fast Read mode
  it Speaks instead — label always matches the action.
- Lite improvements (step 12) device checks: Lite speaks (sound, not the
  silent timer); tap a line → highlight + orange bar, play starts at its
  first word; pinch zooms the font playing and paused; swipe font 8sp per
  swipe; settings gear → settings-only panel, reader hidden; around-text
  toggle shows ±150 words while paused; menu toggle updates the Capture
  label + action at once; Capture label reads "Capture Clipboard to
  Speak"; sidebar tucks to a half-peek after 4s idle, still tappable.
- Lite improvements round #2 (step 13) device checks: pinch zooms in
  Basic too (playing + paused); RSVP swipe changes font smoothly with the
  drag (no 8sp jumps); around-text shows above/below the chunk while
  playing in Focus; Lite reads the whole text, not just the first
  sentence; change speed in Lite → Read tab shows the same value (and
  vice versa), default 236; speed chip → slider, number live while
  dragging, release commits and controls return; toggle the speaker in
  Lite → Read tab shows the same state; titles read "Read Full" / "Read
  Lite"; Read tab top buttons are icons; dismiss the bubble menu by
  outside tap or bubble tap → bubble tucks after 4s; system Back exits
  Lite (from the reader and from settings); Read Full gear opens the same
  settings panel as Lite; menu labels read "Use Bubble For:" and "Speak
  From Clipboard" / "Read From Clipboard".
- Lite improvements round #3 (step 14) device checks: bubble tucks after
  3s idle; Read tab in dark mode shows Focus text + icons readable
  (Lite unchanged); speaker OFF + bubble tap → Lite reads silently
  (no voice, speaker stays OFF in Settings); speaker ON + bubble tap →
  Lite reads with voice; switch style → speaker state unchanged; font
  size slider goes to 72sp; Read tab Active text sits in the top row,
  1 line, long text ellipsized.
- Speak while reading (reverse one-voice path, round #4): Speak starting
  pauses the reader (`SeeLessApp.pauseReaders()` — Lite + Read tab), so
  only one voice ever speaks. Before round #4 Speak flushed the reader's
  audio at the engine and the reader fell back to its timer.
- Round #4 device checks: scrub in all four styles, Lite + Full, playing
  and paused — drag moves the pointer live, no sound during the drag,
  process bar replaces the controls, release resumes only if it was
  playing; tap a word in Basic 2 / Focus 2 paused selects it, long-press
  opens the system menu (Google Translate); Focus 1 paused shows the
  playing layout with around-text fully; Focus 2 around-text is 3 lines
  each side while playing; reading no longer skips sentences when a
  phrase fails to speak; Speak starting pauses the reader.
- Round #5 device checks: scrub direction in all four styles (drag
  right = forward); Focus 1 paused: vertical drag on the centred chunk
  changes the font smoothly, around-text shows the whole document;
  Focus 1 playing around-text is 3 lines each side; Focus 2 long-press
  shows the system menu with Google Translate (Full + Lite).
- Round #6 device checks: long-press a word in Lite shows the app's own
  menu (2 icon buttons: Translate opens Google Translate with the word,
  Copy copies it); long-press in Full shows Translate + Copy + ⋮ (Share
  opens the share sheet, Search the web opens a Google search; no Select
  All anywhere); "Focus font size" + "Context size" sliders in Settings
  (Context size 40% default, around-text scales with the focus size);
  around-text shows by default; Focus 1 paused keeps the focus line
  centred while scrubbing; Lite topbar open-app button (left of the gear)
  opens the main app and closes Lite; finishing a read in Full shows the
  congratulations line + confetti + share row (each share button opens
  its platform with the stats text + repo link); finishing in Lite shows
  congratulations + confetti, then the panel exits after ~3 s (bubble
  stays).
- ORP pivot is highlighted (orange char, centred) but the pivot column is
  not yet a fixed ruler across slides — refinement, not a blocker.
