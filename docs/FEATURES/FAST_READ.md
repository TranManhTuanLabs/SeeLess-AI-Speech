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
  auto-hide Lite only, keep the Smart Bubble.
- **Gestures (middle of the screen) — continuous zoom, one shared
  pointer loop** (`ReaderContent.kt`, same on Lite + Full; full detail in
  `docs/FEATURES/READER_SPEC.md` §6): tap selects a line (highlight +
  orange bar at its left start; play starts from the line's first word);
  pinch (two fingers, playing or paused, both styles) changes font size
  live by finger-span ratio; while reading in Focus, swipe up/down
  changes font size **continuously** on the same scaling path as pinch —
  the size follows the drag distance live (25px ≈ 1sp, no discrete jump;
  **up = bigger, down = smaller**); left/right goes to the next /
  previous sentence. Tap vs swipe splits at a **48dp** threshold, then
  the axis locks so one drag never changes both font and sentence. When
  paused, the full text shows and drags scroll it (Basic list scroll is
  locked while playing, pinch still works). Every gesture path goes
  through one clamp, **14–72sp** (default 28sp), in the shared settings
  store, so Lite and Full always show the same size. The old discrete
  ±8sp swipe step is gone (round #2). The panel is dragged **only by
  its topbar**, so drag never fights reading gestures.
- **Settings panel (shared, Lite + Read Full):** the gear in the topbar
  swaps the reader for a settings-only panel (speed, font size, chunk
  size, style, sound, around-text); the reader hides entirely and is not
  interactable while settings show. One shared component
  (`ui.read.ReaderSettingsPanel`) and one shared settings set — the two
  surfaces only lay it out differently if needed. Strings are English
  (Vietnamese comes with the app language). Later: two shells, translate
  left, read right (read default) — the translate panel is deferred, no
  backend yet.
- **Around text:** a settings toggle ("Show surrounding text"), not a new
  style — while paused in Focus it shows the words around the current
  slide (±150 words) with the slide highlighted; while playing in Focus
  it shows the words around the slide above and below the centred chunk
  (≤20 words each side).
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
- **Two styles** (both in): Style 1 **RSVP Focus** (default — one chunk
  centred, ORP pivot) and Style 2 **Basic Reading** (full-page scroll, whole
  text). Switchable inside the reader.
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
| **RSVP Focus (Style 1, default)** | One chunk centred, ORP pivot char orange (`#F6861F`). |
| **Basic Reading (Style 2)** | Full-page scroll, whole text. |
| **Speed / WPM** | Words per minute, 50–2000, default **236**. One shared value for Lite + Full; chip at the left end of the control row swaps the row for a slider (live number, commit on release). |
| **Font size** | 14–72sp. Pinch (both styles, playing + paused) and continuous vertical swipe while playing (same scaling path, 25px ≈ 1sp); paused swipe scrolls. |
| **Around-text** | "Show surrounding text" toggle: paused Focus shows ±150 words around the slide; playing Focus shows ≤20 words above/below the chunk. |
| **Tap-to-line** | Tap a line (Basic) or the centre (Focus) selects it — highlight + orange bar, play starts from its first word. |
| **Reader speaker** | One shared on/off for Reader across Lite + Full; NOT Speak's speaker. Default OFF, in-memory only. Style switch never changes it and auto-play never forces it on (round #3). Full spec: `docs/FEATURES/READER_SPEC.md` §4. |
| **Lite panel theme** | The Lite panel's current theme is the settled design (do not keep revising it as a draft). Future maybe (Manh 2026-12-02, NOT implemented, may never be done): Lite may later follow light mode / light theme; its current colors are the dark theme's. |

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
| 14. Lite improvements round #3 | 7 commits (6 code + 1 docs), branch `feature/lite-overlay-improvements` | Sidebar auto-tuck 4s → 3s; Read tab (Full only) uses explicit theme colors so RSVP Focus text + icons stay readable in dark mode (Lite untouched — its background is always that color); bubble tap no longer forces the speaker on — Lite auto-plays honoring the stored speaker value (OFF = silent WPM pacing, ON = voice); style switch no longer mutes the speaker; font size max 48sp → 72sp (min 14sp, default 28sp); Active text moved into the Read tab top row, 1 line with ellipsis (no "ActiveText: " prefix, no manual 80-char cut). Lite light theme NOT done (future maybe, Manh 2026-12-02). |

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
- Speak while reading (reverse one-voice path): Speak flushes the reader's
  audio at the engine and the reader falls back to its timer; the reader
  does not pause itself. A proper takeover path is follow-up work, not this
  branch.
- ORP pivot is highlighted (orange char, centred) but the pivot column is
  not yet a fixed ruler across slides — refinement, not a blocker.
