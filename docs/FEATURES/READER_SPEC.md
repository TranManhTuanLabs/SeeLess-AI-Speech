# Reader Spec — Read Lite + Read Full (RSVP)

**Status:** current as of 0.9.12 + round #6 (2026-12-03), branch
`feature/lite-overlay-improvements`. One shared RSVP engine, two surfaces.
**Sources (truth):** `:reader` (`RsvpEngine`, `TokenIndexMap`,
`WordPlayer`, `ReaderViewModel`, `ReaderSettingsStore`) ·
`ui/read/ReadScreen.kt`, `ui/read/ReaderContent.kt`,
`ui/read/ReaderSettingsPanel.kt` · `ui/lite/LiteReaderOverlayManager.kt`,
`ui/lite/LiteReaderPanel.kt` · `ui/SeeLessAppRoot.kt` ·
`overlay/SmartBubbleController.kt`, `overlay/SmartSidebarOverlayManager.kt` ·
`clipboard/ClipboardCaptureActivity.kt` · `SeeLessApp.kt`.
**Related:** `docs/FEATURES/FAST_READ.md` (decisions + progress) ·
`docs/UX/MAIN_NAVIGATION_UX.md` · `docs/UX/SETTINGS_UX.md`.

Names (use everywhere): in-app reader = **Read Full**, overlay reader =
**Read Lite**, tab label stays **Read**. Four styles: **Focus 1**,
**Focus 2** (default), **Basic 1**, **Basic 2**. "RSVP" is the engine
name; the display label is Focus.

## 1. Surfaces

| | Read Lite (overlay) | Read Full (Read tab) |
|---|---|---|
| Window | `WindowManager` `TYPE_APPLICATION_OVERLAY`, centred, 92% wide × 72% tall, rounded 20dp surface | In-app page (`ReadScreen`, tab index 1) |
| Entry | Bubble tap in Fast Read mode; Read tab "Open Lite overlay" icon | Bottom nav **Read** tab (2nd of Home, Read, Speak, Voices, Settings) |
| Title | "Read Lite" + position "N / total" in the topbar | Root top bar shows "Read"; `ReadScreen` title "Read Full" only when `showTopTitle` (the real tab passes `false`, so the top row shows the Active text instead) |
| Auto-play on open | Bubble tap: yes (F2). Read tab icon: no — opens paused (F3) | N/A (in-app; first non-blank ActiveText loads once, later changes need Reload) |
| Close | X, system Back / swipe-back, or reading finishes (congratulations + confetti ~3 s, then auto-hide) | No close — it is a tab; leaving the tab keeps the reader state |
| App underneath | Keeps running, never paused or reloaded (no Activity; overlay window takes focus only) | — |

## 2. Buttons

### 2.1 Lite topbar (top-right X, gear)

| Control | What it does | States / notes |
|---|---|---|
| **X (Close)** | `viewModel.stop()` (pause + back to word 0) + remove the panel | Always visible. The Smart Bubble stays. |
| **Open main app** | Opens the main app straight to the Read tab + closes Lite (`onOpenMainApp` → launch intent with `extra_open_tab=read`, then `onClose`) | Left of the Settings gear (round #6). Same launch pattern as the sidebar's `onOpenMainApp` (`getLaunchIntentForPackage`, `NEW_TASK | REORDER_TO_FRONT`). |
| **Gear (Settings)** | Toggles the shared settings panel | While settings show, the reader content + control row are replaced entirely — the reader hides and is not interactable. Tap gear / back arrow again to return. |
| **Position text** | Read-only "N / total" (`currentWordIndex + 1 / totalWords`) | Topbar, next to the title. |
| **Drag handle (40×4dp pill, top centre)** | Visual only | The whole topbar row is the drag area (`detectDragGestures` → window `moveBy`); dragging anywhere else never moves the panel, so drag cannot fight reading gestures. |

### 2.2 Control row (shared by Lite + Read Full, same component + state)

Order left → right: **[Speed chip] [Style chip] [Play/Pause] [Speaker]**.

| Control | What it does | States / notes |
|---|---|---|
| **Speed chip** ("236 WPM") | Tap swaps the whole row for a slider | Slider shows the live number while dragging; **release commits the value at the release position and the controls return at once** (no ✓, no re-tap). Tapping the number (or the reading area) dismisses without changing the value. Range 50–2000, default 236. |
| **Style chip** ("Focus 1" / "Focus 2" / "Basic 1" / "Basic 2") | Cycles Focus 1 → Focus 2 → Basic 1 → Basic 2 | Label shows the current style. Switch rebuilds the document keeping the current word (resumes playing if it was playing); **never changes the speaker, font size, or speed**. |
| **Play / Pause** | `togglePlayPause()` | Icon is Pause while playing, PlayArrow while paused. Play clears any tapped-line/word selection. |
| **Speaker (Sound)** | `setSpeechEnabled(!current)` — the Reader speaker on/off | Icon VolumeUp (on) / VolumeOff (off). **One shared value for Lite + Full** (see §4). Tapping mid-read toggles voice at once. |

### 2.3 Settings panel (shared, `ReaderSettingsPanel` — English strings)

Opened by the gear on either surface. Replaces the reader (never shown
alongside it). Back arrow (top-left) returns to reading.

| Control | Range / default | Notes |
|---|---|---|
| **Speed** slider | 50–2000 WPM, default **236** | Live number while dragging; commits on release. |
| **Focus font size** slider | 14–72sp, default **28sp** | Live number while dragging; commits on release. No document rebuild (font only). |
| **Context size** slider | 25–100% of the focus size, default **40%** (Mac options 25/30/35/40/50/60/75/100) | Around-text size = focus size × ratio (round #6, replaces focus−8sp, floor 12sp). No document rebuild. |
| **Words per slide** slider | 1–6, default **1** | Steps of 1. Changing it rebuilds the document (keeps the current word). |
| **Reading style** chip | Focus 1 / Focus 2 / Basic 1 / Basic 2 | Same toggle as the control-row style chip. |
| **Sound** switch | Off by default | The same shared Reader speaker value as the control-row speaker icon. |
| **Show surrounding text** switch | On by default (round #6, was off) | Around-text (see §5). In-memory store — the default applies on every launch. |

All six values are **one shared set** (`ReaderSettingsStore`, one
`StateFlow<ReaderSettings>` held by `SeeLessApp`): a change on either
surface is visible on the other at once. All are **in-memory only** —
nothing is persisted across app restarts.

### 2.4 Read tab top row (icon-only, left → right)

| Control | What it does | Notes |
|---|---|---|
| **Active text** (not a button) | Shows the current ActiveText, 1 line, `maxLines = 1`, overflow ellipsis, no "ActiveText: " prefix | Occupies the title slot when `showTopTitle = false` (the real tab). Empty → "(none)". |
| **Refresh** | Reloads the current ActiveText into the reader | Disabled when there is no ActiveText. |
| **Open Lite overlay** | Opens the same text in the Lite panel, **paused** | Disabled when there is no ActiveText. |
| **Gear** | Opens the same shared settings panel as Lite (§2.3) | Always enabled. |

## 3. Flows (đường đi)

**F1 — Bubble tap, Speak mode.** Tap → focused clipboard capture →
`captureClipboardNowAndSpeak()` → `PlaybackController.play()` speaks the
text from the start. The Reader is not involved; the Reader speaker value
is never read or written on this path.

**F2 — Bubble tap, Fast Read mode.** Tap → focused capture
(`ClipboardCaptureActivity`, `EXTRA_OPEN_LITE_READER`) → Lite opens and
**auto-plays at once** (`show(..., autoPlay = true)` → `play()`), honouring
the stored speaker value: OFF = silent WPM pacing, ON = voice. The main
app never opens, so the app under the bubble keeps its place. Auto-play
never forces the speaker on (round #3 removed the
`setSpeechEnabled(true)` line; zero production call sites remain).

**F3 — Read tab → Open Lite.** Tap the Open Lite icon → `show(text, lang)`
with `autoPlay` default `false` → Lite opens **paused**; press Play to
start. If the panel is already open, it reloads the text instead.

**F4 — Gear → settings.** Tap the gear (Lite topbar or Read tab top row)
→ the shared settings panel replaces the reader entirely. Back arrow (or
gear again) returns to reading. In Lite, Back while settings show also
exits the panel like X.

**F5 — Speed chip → slider.** Tap the speed chip (left end of the control
row) → the whole row becomes `[number] [slider]`; the number follows the
drag live; **release commits the value at the release position and the
control row returns at once**. Tapping the number (or the reading area)
cancels without changing the value. The settings-panel Speed slider works
the same way (live number, commit on release).

**F6 — Style switch.** Tap the style chip (control row or settings panel)
→ style cycles to the next of Focus 1 → Focus 2 → Basic 1 → Basic 2,
document rebuilds keeping the current word (resumes playing if it was
playing and not finished). Speaker, font size and speed are untouched.

**F7 — Back / swipe-back exits Lite.** The overlay window takes focus (no
`FLAG_NOT_FOCUSABLE`), so `KEYCODE_BACK` reaches the panel and hides it
like X — from the reader and from its settings. The app underneath keeps
running (its Activity is not paused). **Home does NOT exit Lite:** no
reliable system signal (`ACTION_CLOSE_SYSTEM_DIALOGS` deprecated since
Android 12; only AccessibilityService window-state events or UsageStats
polling would work — both need user opt-in, not implemented).

**F8 — Reading finishes.** `WordPlayer.finished` fires →
`ReaderViewModel` freezes the elapsed wall-clock seconds (first play →
finish) in `uiState.elapsedSeconds`. Full shows the completion block
("Congratulations! You just read X words in Y minutes, Z seconds!" +
share row, directly above the controls) + confetti over the whole tab
(hand-drawn Canvas, 1 play). Lite shows congratulations + confetti +
share row (same hand-drawn icons as Full), anchored to the bottom of
the panel directly above the controls, in the panel
for ~6 s, then closes itself (`LaunchedEffect` → `onClose()`); the
Smart Bubble stays. The congratulations line is a turmeric pill with
white text on both surfaces (Manh 2026-12-03). The manager no longer hides on `finished` (the
panel owns the delay). Replay / tap-after-finish / reload / stop reset
the elapsed time, so the celebration hides.

**F9 — Menu capture row = opposite of the tap mode.** Long-press the
bubble → expand menu. Row 1 is the mode toggle ("🫧 Use Bubble For:
Speak / Fast Read"); row 2 is the Capture row and always does the
**opposite** of the current tap mode: Speak mode → "📖 Read From
Clipboard" (opens Lite), Fast Read mode → "🔊 Speak From Clipboard".
The row's label and action are re-read live, so toggling the mode inside
the open menu updates the Capture row at once (menu closes ~2s after a
mode toggle so the change is visible). Full locked menu order: Use Bubble
For → Capture row → STOP → Replay → Translate + Speak (placeholder) →
Summarize + Speak (placeholder) → Hide sidebar → Open AI Speech.

**F10 — Tap to select.** Basic 1: tap a line → it is selected (stronger
highlight + orange bar at its left start) and play starts from its first
word. Basic 2: tap a word → it is selected (highlighted) and play starts
from it; long-press + drag selects a passage and opens the app's own
selection menu (round #6 custom `TextToolbar` — menu row icons only in
both; Translate + Copy + Select All icons + ⋮ → Share / Search
the web (icon + text) on both surfaces; round C own selection tracking — the text is captured
while the selection is alive, no `SelectionContainer`, no clipboard
readback).
Focus 1: tap the centre → the current line is selected the same way.
Focus 2 (paused): tap a word → it is selected and play starts from it;
long-press + drag selects a passage and opens the app's own menu. Play,
load, or a scrub clears the selection.

**F11 — Centre gestures (both styles).** Tap, pinch and swipe share one
pointer loop (§6): pinch changes font size in both styles, playing or
paused; vertical swipe while playing in Focus changes font size live
(continuous, same path as pinch); paused Focus 1: a vertical drag
starting on the centred chunk changes the font the same way, a drag
starting on the around-text scrolls it instead. Horizontal drag scrubs
in all four styles, playing or paused — the pointer steps with the
finger (drag right = forward, drag left = back — reversed round #5
after live test), the voice pauses during the drag, the control row
shows the process bar, and release resumes only if it was playing.
While paused, vertical drags scroll the text (except the Focus 1 chunk
drag). The panel is dragged only by its topbar (§2.1).

**F12 — One voice, both ways.** When the reader starts speaking it asks
the app to stop other playback first (`speechStarting` hook; in the Read
tab the same hook stops `PlaybackController`). The reverse path is a
pause: when Speak starts, the app pauses the reader
(`SeeLessApp.pauseReaders()` — Lite via `liteReaderOverlay.pauseReading()`,
Read tab via `fullReaderPause`), so only one voice ever speaks.

## 4. Speaker (loa) — one shared Reader value

- **One on/off value for Reader across Lite + Full**, a field of the shared
  `ReaderSettings` (`speechEnabled`). Both surfaces' ViewModels forward
  store changes to their own player; a toggle writes the player at once
  locally plus the store, so the other surface follows immediately.
- **NOT Speak's speaker.** Speak has no speaker toggle and speaks
  unconditionally on its path (F1); the Reader speaker value is never
  touched there.
- **Default OFF.** In-memory only — not persisted across app restarts.
- **Auto-play never forces it on** (round #3). Bubble tap with OFF opens
  Lite reading silently on the WPM timer; with ON it reads with voice.
  The stored value survives the tap (no store write on auto-play).
- **Style switch never changes it** (round #3 removed the mute-on-switch).
- **Mid-read toggle works:** tapping the speaker icon (control row) or
  the Sound switch (settings panel) flips voice on/off at once.
- Voice rate follows the same WPM: `speechRate = (wpm / 150).coerceIn(0.1,
  3.0)` (uncalibrated — needs a live listening test).

## 5. Styles

Four styles in two families (round #4). The style chip cycles
Focus 1 → Focus 2 → Basic 1 → Basic 2; the settings panel lists all
four. Default: **Focus 2**.

| | Focus 1 | Focus 2 | Basic 1 | Basic 2 |
|---|---|---|---|---|
| View | One chunk (1–6 words) centred; ORP pivot char orange `#F6861F`, bold, centred (`pivotWordIndex = wordCount / 2`, `pivotCharIndex = word.length / 2`) | Same chunk view as Focus 1 | Full page of lines (≤12 words each) in a scrollable list | Same full page as Basic 1 |
| Pacing | One slide at a time (slide delay `Σ 60000/WPM × (1+extras) − 30ms`, floor 50ms) | Same as Focus 1 | One line at a time (line delay from its word count + WPM); the list auto-scrolls to the current line while playing (and while scrubbing), user scrolling locked while playing | Same as Basic 1 |
| Around-text ON | Playing: ≤20 words above + ≤20 words below the chunk (smaller, `onSurfaceVariant`, max **3** lines each). Paused: **like playing, around-text shown fully — the whole document around the slide** (scrollable, like a paper page) | Playing: same as Focus 1. Paused: ±150 words around the slide, slide words highlighted (orange 35% + bold), scrollable | N/A — the full text is already visible; the toggle only affects Focus | Same as Basic 1 |
| Around-text OFF | Playing: chunk only. Paused: like playing (Focus 1 always shows the playing layout when paused) | Playing: chunk only. Paused: full text, current word highlighted | Same as ON | Same as ON |
| Tap (paused) | Centre tap selects the current line | Tap a word selects it (play starts from it) | Tap a line selects it | Tap a word selects it (play starts from it) |
| Long-press (paused) | — (menu not offered on the chunk view) | Opens the app's own selection menu (round #6 menu, round C selection) | — | Opens the app's own selection menu (round #6 menu, round C selection) |
| Gestures | Pinch + vertical-swipe font (playing anywhere; paused on the centred chunk), horizontal-drag scrub (§6); paused drag scrolls except a chunk drag | Pinch + vertical-swipe font while playing, horizontal-drag scrub (§6); paused drag scrolls | Pinch font (§6); drag scrolls only while paused (scroll locked while playing); horizontal-drag scrub (§6); rows are clickable, so the gesture loop takes the down event unconsumed | Same as Basic 1, except rows are not line-clickable (words are tappable instead) |

- **Dark mode:** Read tab uses explicit `onSurface` text + icon tints
  (round #3) so Focus text stays readable in dark mode. Basic: current
  line `onSurface`, others `onSurfaceVariant`.
- **Lite theme:** The Lite panel follows the app theme (System/Light/Dark)
  via `SeeLessTheme` + `colorScheme` — already live, no separate work.
- **Selection menu (round #6; round #5's diagnosis was wrong):** long-pressing a word showed the selection
  handles but the floating menu never appeared (live test 2026-12-02).
  Round #5 blamed the word tap detector (it consumed the press) and
  fixed it — correct, but at the wrong layer: the system menu never
  appears here at all. Traced in real code + AOSP/Compose source: the
  Lite overlay window has no `DecorView`, so
  `ViewRootImpl.startActionModeForChild()` always returns null and the
  floating ActionMode is never created; and Compose's
  `AndroidTextToolbar.showMenu` only wires Copy/Paste/Cut/Select All and
  never receives the selected text, so it cannot add Translate (other
  apps use a system TextView, whose TextClassifier adds Translate + ⋮).
  The app now draws its own menu via a custom `TextToolbar`
  (`ReaderTextToolbar` + `ReaderSelectionMenuHost`, provided above
  `ReaderContent` on each surface). Both surfaces are icons only:
  Translate, Copy, Select All icons + ⋮ opening Share + Search the
  web (icon + text inside the dropdown). Select All was added
  2026-12-03 (Manh: dragging a long passage is tedious — one tap
  grabs it all; reverses the 00:00 "no Select All anywhere" call).
  Round C: the selection
  itself is the reader's own — long-press + drag tracked in
  `WordSelectableText` (word-snapped, text captured while alive,
  highlight drawn per line); no `SelectionContainer`, no clipboard
  readback (the Compose copy-readback died 18/18 on device). Translate
  resolves the captured drag selection first, else the tapped word,
  and opens Google Translate's floating panel (target
  Vietnamese) — an `ACTION_PROCESS_TEXT` intent (`EXTRA_PROCESS_TEXT`
  + readonly) whose activity is resolved at runtime via
  `queryIntentActivities` (the `com.google.android.apps.translate`
  entry, pinned with `setClassName`, so no app chooser); when the
  Translate app is absent, the web URL opens instead. In Lite,
  Translate hides the panel again (Manh 2026-12-03, live test on
  Build #123 proved the dialog-style popup IS covered by the overlay
  panel — the 2026-12-03 "panel stays visible" try is reverted): the
  hide only pauses, so the panel comes back by itself after 6 s at
  the same word, still paused, and Play resumes from there; a bubble
  tap with the same text resumes the paused panel, new text loads
  fresh. Why the hide + timer is forced (technical limitation, Manh
  2026-12-03): the Lite panel is a `TYPE_APPLICATION_OVERLAY` window,
  which always sits above normal app windows, while the Translate
  popup is a dialog-themed normal Activity — so it opens UNDER the
  panel and can never float above it. That is why Translate must hide
  the panel instead of leaving it visible, and why the panel can only
  come back by timer + bubble tap: Android gives no reliable signal
  for when the user closes the Translate popup (detecting the close
  with a trampoline activity was considered and rejected — fragile
  across Android versions and OEMs). The 6 s is a heuristic, not a
  guarantee: it covers a quick lookup + closing Translate first; if
  the user stays in Translate longer than 6 s, the panel still returns
  while the popup is open, and translating a second word then sends
  the new text to a popup still holding the old text (Translate does
  not take the new word). Dictionary links (2026-12-03, Manh): a row of Oxford /
  Cambridge / Google / YouGlish / Cambridge Vi appears when the user
  selects text, in both Full and Lite, directly above the controls
  (part of the bottom bar); lookup word = the selected word (drag selection first,
  else the tapped word; multi-word → first word). The row hides while
  the celebration shows the social share row. The links are copied
  verbatim from the Mac repo's built-in defaults (`DictionaryLink.swift`)
  with `{word}` / `{text}` templates; tapping one opens a Chrome Custom
  Tab (fallback: default browser). Each button shows the publisher's
  favicon (16dp) + the link name, Mac `DictionaryBarView` style — favicon
  loads async from Google's favicon service by domain only (the lookup
  text is never sent); until it loads (or when it fails) the button shows
  the first letter of the name in a faint rounded tile. Settings has a "Mở từ điển bằng"
  chooser (Custom Tab / WebView, default Custom Tab); WebView arrives
  in a separate commit 2. Customization (2026-12-04, Manh): Settings has
  a "Dictionary links" section, Full only (Lite's Settings hides it) —
  any link (built-in or custom) can be deleted, none can be edited; a
  custom link is added by name + URL template with the same
  {word}/{text} placeholders; Reset restores the 5 defaults. The
  effective list (defaults minus deleted plus customs) is stored in one
  AppFeaturePreferences field and read by the row on every selection;
  an empty effective list shows no row. Follow-up 2026-12-03: the text-loss bug is in BOTH Lite and Full
  (the Translate app opens empty in both — the web URL's `?text=` is a
  browser-SPA parameter the app does not read; see the research report
  `research_notes/google-translate-floating-panel-triggers-20261202-2235`).
  An earlier implementation targeted the popup activity by its
  hard-coded class (`copydrop.CopyDropActivity` + internal `key_*`
  extras, textfairy) — replaced before live test by the runtime-resolved
  approach above, per Manh's decision: no hard-coded class, no
  `ACTION_TRANSLATE`, no internal extras. The old
  comment at `ReaderContent.kt` blaming the detector is corrected.
  Focus 1 paused keeps the focus line centred between the two
  around-texts while scrubbing (round #6 — the `FocusWithContext`
  column scrolls to follow the chunk as the word changes).
- **Speech failure (round #4):** a phrase whose `speak()` returns false
  is retried once; a second failure steps exactly **one phrase** — never
  a whole line — so a failed phrase costs at most one phrase in both
  families (the old timer fallback skipped a whole line in Basic, which
  is how sentences were skipped). Stale TTS callbacks are fenced by
  utteranceId, so a previous utterance's stop/error cannot kill the
  current phrase.

## 6. Gestures — continuous zoom (pinch + swipe share one font path)

One shared pointer loop (`ReaderContent.kt`, centre area, both surfaces):
tap, swipe and pinch live in a single `awaitPointerEventScope` — a
second finger would fight separate tap/drag detectors, so they share one
loop, restarted on every touch-down. **There are no discrete font steps:**
pinch and swipe both move the size live, on the same scaling path.

- **Pinch (two fingers, both styles, playing or paused):** font size
  follows the finger-span ratio live: `newSize = size × span / lastSpan`.
  Fingers apart = bigger, together = smaller. Pinch consumes the events.
- **Continuous font swipe (Focus only):** a vertical drag changes the
  font live on the same path as pinch: `newSize =
  fontSizeAtGestureStart − dragY × 0.04` (`FONT_DRAG_SP_PER_PX = 0.04f`,
  i.e. 25px ≈ 1sp; a 200px swipe ≈ 8sp, the old discrete step, but live
  like pinch). **Up = bigger, down = smaller** (dragging up makes `dragY`
  negative, so the size grows). While playing it works anywhere; paused
  Focus 1 only for a drag that starts on the centred chunk — the chunk
  is the font handle (`onGloballyPositioned` reports its Y range to the
  gesture loop; a drag starting on the around-text scrolls it instead),
  and the loop takes the drag before the axis locks so the text does not
  scroll under the finger first.
- **Tap vs swipe:** a touch counts as a swipe only past a **48dp**
  threshold; below it, it is a tap. Past the threshold the axis locks
  (vertical vs horizontal, whichever moved more), so one drag can never
  change both the font and the scrub position.
- **Scrub — horizontal drag (all four styles, playing or paused):** the
  single horizontal swipe type (round #4; the old sentence-jump swipe is
  gone). On the first step the voice pauses (`beginScrub`, pointer
  kept); then the pointer steps with the finger — Focus ~1 word per
  10px, Basic 1 line per 50dp, remainder carries over between events, so
  the motion is 1:1 with no dead zone after the lock and no debounce.
  Drag right = forward, drag left = back (reversed round #5 after live
  test — the page-turn direction felt backwards). The control row shows the process
  bar (`currentWordIndex / (totalWords − 1)`, display only — the reading
  area is the scrub input) with the position text; on release the
  controls return and reading resumes from the scrubbed word **only if
  it was playing before the drag**, otherwise it stays paused there.
  Basic auto-scroll glides to the focus line (each step retargets the
  scroll animation). The voice never restarts per step, so there is no
  stutter and no stop/restart race while scrubbing.
- **Paused:** vertical drags scroll the text — except a paused Focus 1
  drag starting on the centred chunk, which resizes the font (the loop
  consumes it before the axis locks). Paused Focus 1 also keeps the
  focus line centred between the two around-texts while scrubbing
  (round #6 — the `FocusWithContext` column scrolls to follow the chunk
  as the word changes). Single-finger drags are otherwise
  never consumed by the gesture loop, so the scroll container always
  gets them. In Basic
  the list scroll is locked while playing (`userScrollEnabled =
  !isPlaying`), so a drag there does nothing while playing; pinch still
  works. Horizontal drags are consumed once the axis locks, so scrubbing
  never scrolls.
- **Tap:** Focus centre tap selects the current line (F10); Basic 1 row
  taps select a line (rows are clickable); Focus 2 / Basic 2 word taps
  select a word. A centre tap also dismisses the speed slider.
- **Basic rows eat the down event** (`clickable`), so the loop takes the
  first down unconsumed (`awaitFirstDown(requireUnconsumed = false)`) —
  otherwise pinch/swipe would never start in Basic.
- **One clamp, one value:** every gesture path funnels through the
  single `setFontSizeSp()`, clamped to **14–72sp** (default 28sp), and
  writes the shared `ReaderSettingsStore` — Lite and Full always show
  the same font size, and the settings-panel slider shows the same value.
- **Superseded:** the round #1 discrete ±8sp swipe step is gone
  (round #2). The panel itself is dragged only by its topbar (§2.1),
  never by the centre, so panel drag cannot fight reading gestures.

## 7. Settings values (one shared set, in-memory only)

| Setting | Range | Default |
|---|---|---|
| Speed (WPM) | 50–2000 | **236** |
| Focus font size | 14–72sp | **28sp** |
| Context size | 25–100% of the focus size (Mac options) | **40%** |
| Words per slide (chunk) | 1–6 | **1** |
| Reading style | Focus 1 / Focus 2 / Basic 1 / Basic 2 | **Focus 2** |
| Show surrounding text | on / off | **on** |
| Reader speaker | on / off | **off** |

The bubble mode is separate and **persisted**: `bubble_mode` pref
(`speak` / `fast_read`, default `speak`), one setting shared by the
Settings "Use Bubble For" control and the bubble menu's first row.

## 8. Not done (do not claim)

- Home / swipe-up-to-home exiting Lite (no reliable signal — §3 F7).
- Translate panel (placeholder, no backend; two-shell panel later).
- Persisting Reader settings across restarts (in-memory only).
- Per-word or block highlight on another app's own text (no Android API);
  word highlight only inside SeeLess's own panels.
