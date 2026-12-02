# Reader Spec — Read Lite + Read Full (RSVP)

**Status:** current as of 0.9.12 + round #3 (2026-12-02), branch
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
**Read Lite**, tab label stays **Read**. Style 1 = **RSVP Focus** (default),
Style 2 = **Basic Reading**.

## 1. Surfaces

| | Read Lite (overlay) | Read Full (Read tab) |
|---|---|---|
| Window | `WindowManager` `TYPE_APPLICATION_OVERLAY`, centred, 92% wide × 72% tall, rounded 20dp surface | In-app page (`ReadScreen`, tab index 1) |
| Entry | Bubble tap in Fast Read mode; Read tab "Open Lite overlay" icon | Bottom nav **Read** tab (2nd of Home, Read, Speak, Voices, Settings) |
| Title | "Read Lite" + position "N / total" in the topbar | Root top bar shows "Read"; `ReadScreen` title "Read Full" only when `showTopTitle` (the real tab passes `false`, so the top row shows the Active text instead) |
| Auto-play on open | Bubble tap: yes (F2). Read tab icon: no — opens paused (F3) | N/A (in-app; first non-blank ActiveText loads once, later changes need Reload) |
| Close | X, system Back / swipe-back, or reading finishes (auto-hide) | No close — it is a tab; leaving the tab keeps the reader state |
| App underneath | Keeps running, never paused or reloaded (no Activity; overlay window takes focus only) | — |

## 2. Buttons

### 2.1 Lite topbar (top-right X, gear)

| Control | What it does | States / notes |
|---|---|---|
| **X (Close)** | `viewModel.stop()` (pause + back to word 0) + remove the panel | Always visible. The Smart Bubble stays. |
| **Gear (Settings)** | Toggles the shared settings panel | While settings show, the reader content + control row are replaced entirely — the reader hides and is not interactable. Tap gear / back arrow again to return. |
| **Position text** | Read-only "N / total" (`currentWordIndex + 1 / totalWords`) | Topbar, next to the title. |
| **Drag handle (40×4dp pill, top centre)** | Visual only | The whole topbar row is the drag area (`detectDragGestures` → window `moveBy`); dragging anywhere else never moves the panel, so drag cannot fight reading gestures. |

### 2.2 Control row (shared by Lite + Read Full, same component + state)

Order left → right: **[Speed chip] [Style chip] [Play/Pause] [Speaker]**.

| Control | What it does | States / notes |
|---|---|---|
| **Speed chip** ("236 WPM") | Tap swaps the whole row for a slider | Slider shows the live number while dragging; **release commits the value at the release position and the controls return at once** (no ✓, no re-tap). Tapping the number (or the reading area) dismisses without changing the value. Range 50–2000, default 236. |
| **Style chip** ("RSVP" / "Basic") | Toggles Style 1 ↔ Style 2 | Label shows the current style. Switch rebuilds the document keeping the current word (resumes playing if it was playing); **never changes the speaker, font size, or speed**. |
| **Play / Pause** | `togglePlayPause()` | Icon is Pause while playing, PlayArrow while paused. Play clears any tapped-line selection. |
| **Speaker (Sound)** | `setSpeechEnabled(!current)` — the Reader speaker on/off | Icon VolumeUp (on) / VolumeOff (off). **One shared value for Lite + Full** (see §4). Tapping mid-read toggles voice at once. |

### 2.3 Settings panel (shared, `ReaderSettingsPanel` — English strings)

Opened by the gear on either surface. Replaces the reader (never shown
alongside it). Back arrow (top-left) returns to reading.

| Control | Range / default | Notes |
|---|---|---|
| **Speed** slider | 50–2000 WPM, default **236** | Live number while dragging; commits on release. |
| **Font size** slider | 14–72sp, default **28sp** | Live number while dragging; commits on release. No document rebuild (font only). |
| **Words per slide** slider | 1–6, default **1** | Steps of 1. Changing it rebuilds the document (keeps the current word). |
| **Reading style** chip | RSVP / Basic | Same toggle as the control-row style chip. |
| **Sound** switch | Off by default | The same shared Reader speaker value as the control-row speaker icon. |
| **Show surrounding text** switch | Off by default | Around-text (see §5). |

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
→ style flips, document rebuilds keeping the current word (resumes
playing if it was playing and not finished). Speaker, font size and speed
are untouched.

**F7 — Back / swipe-back exits Lite.** The overlay window takes focus (no
`FLAG_NOT_FOCUSABLE`), so `KEYCODE_BACK` reaches the panel and hides it
like X — from the reader and from its settings. The app underneath keeps
running (its Activity is not paused). **Home does NOT exit Lite:** no
reliable system signal (`ACTION_CLOSE_SYSTEM_DIALOGS` deprecated since
Android 12; only AccessibilityService window-state events or UsageStats
polling would work — both need user opt-in, not implemented).

**F8 — Reading finishes.** `WordPlayer.finished` fires → Lite auto-hides
(`hide()`); the Smart Bubble stays. In the Read tab the reader simply
stops at the end (no auto-hide — it is a tab).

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

**F10 — Tap-to-line.** Basic: tap a line → it is selected (stronger
highlight + orange bar at its left start) and play starts from its first
word. Focus: tap the centre → the current line is selected the same way.
Play, load, or a sentence seek clears the selection.

**F11 — Centre gestures (both styles).** Tap, pinch and swipe share one
pointer loop (§6): pinch changes font size in both styles, playing or
paused; vertical swipe while playing in Focus changes font size live
(continuous, same path as pinch); horizontal swipe while playing in Focus
goes to the previous/next sentence; while paused drags scroll the text.
The panel is dragged only by its topbar (§2.1).

**F12 — One voice.** When the reader starts speaking it asks the app to
stop other playback first (`speechStarting` hook; in the Read tab the same
hook stops `PlaybackController`). The reverse path is not a takeover: if
Speak starts while reading, Speak flushes the reader's audio at the engine
and the reader falls back to its silent WPM timer (the reader does not
pause itself).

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

| | Style 1 — RSVP Focus (default) | Style 2 — Basic Reading |
|---|---|---|
| View | One chunk (1–6 words) centred; ORP pivot char orange `#F6861F`, bold, centred (`pivotWordIndex = wordCount / 2`, `pivotCharIndex = word.length / 2`) | Full page of lines (≤12 words each) in a scrollable list |
| Pacing | One slide at a time (slide delay `Σ 60000/WPM × (1+extras) − 30ms`, floor 50ms) | One line at a time (line delay from its word count + WPM); the list auto-scrolls to the current line while playing, user scrolling locked while playing |
| Around-text ON | Playing: ≤20 words above + ≤20 words below the chunk (smaller, `onSurfaceVariant`, max 2 lines each). Paused: ±150 words around the slide, slide words highlighted (orange 35% + bold), scrollable | N/A — the full text is already visible; the toggle only affects Focus |
| Around-text OFF | Playing: chunk only. Paused: full text, current word highlighted | Same as ON |
| Tap | Centre tap selects the current line | Tap a line selects it |
| Gestures | Pinch + vertical-swipe font, horizontal-swipe sentence seek (playing); paused drag scrolls — see §6 | Pinch font (§6); drag scrolls only while paused (scroll locked while playing); rows are clickable, so the gesture loop takes the down event unconsumed |
| Dark mode | Read tab: explicit `onSurface` text + icon tints (round #3) so Focus text stays readable in dark mode | Same explicit colors (current line `onSurface`, others `onSurfaceVariant`) |
| Lite theme | The Lite panel keeps its own settled colors (dark-theme colors); a light-theme Lite is a future maybe, not implemented | Same |

## 6. Gestures — continuous zoom (pinch + swipe share one font path)

One shared pointer loop (`ReaderContent.kt`, centre area, both surfaces):
tap, swipe and pinch live in a single `awaitPointerEventScope` — a
second finger would fight separate tap/drag detectors, so they share one
loop, restarted on every touch-down. **There are no discrete font steps:**
pinch and swipe both move the size live, on the same scaling path.

- **Pinch (two fingers, both styles, playing or paused):** font size
  follows the finger-span ratio live: `newSize = size × span / lastSpan`.
  Fingers apart = bigger, together = smaller. Pinch consumes the events.
- **Continuous font swipe (Focus only, while playing):** a vertical drag
  changes the font live on the same path as pinch: `newSize =
  fontSizeAtGestureStart − dragY × 0.04` (`FONT_DRAG_SP_PER_PX = 0.04f`,
  i.e. 25px ≈ 1sp; a 200px swipe ≈ 8sp, the old discrete step, but live
  like pinch). **Up = bigger, down = smaller** (dragging up makes `dragY`
  negative, so the size grows).
- **Tap vs swipe:** a touch counts as a swipe only past a **48dp**
  threshold; below it, it is a tap. Past the threshold the axis locks
  (vertical vs horizontal, whichever moved more), so one drag can never
  change both the font and the sentence.
- **Horizontal swipe (Focus only, while playing):** past the threshold,
  **left = next sentence, right = previous sentence**
  (`seekToNextSentence()` / `seekToPreviousSentence()`).
- **Paused:** drags scroll the text. Single-finger drags are never
  consumed by the gesture loop, so the scroll container always gets
  them — a paused swipe never changes the font. In Basic the list scroll
  is locked while playing (`userScrollEnabled = !isPlaying`), so a drag
  there does nothing while playing; pinch still works.
- **Tap:** Focus centre tap selects the current line (F10); Basic row
  taps select a line (rows are clickable). A centre tap also dismisses
  the speed slider.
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
| Font size | 14–72sp | **28sp** |
| Words per slide (chunk) | 1–6 | **1** |
| Reading style | RSVP Focus / Basic Reading | **RSVP Focus** |
| Show surrounding text | on / off | **off** |
| Reader speaker | on / off | **off** |

The bubble mode is separate and **persisted**: `bubble_mode` pref
(`speak` / `fast_read`, default `speak`), one setting shared by the
Settings "Use Bubble For" control and the bubble menu's first row.

## 8. Not done (do not claim)

- Home / swipe-up-to-home exiting Lite (no reliable signal — §3 F7).
- Translate panel (placeholder, no backend; two-shell panel later).
- Lite light theme (future maybe, Manh 2026-12-02).
- Persisting Reader settings across restarts (in-memory only).
- Per-word or block highlight on another app's own text (no Android API);
  word highlight only inside SeeLess's own panels.
