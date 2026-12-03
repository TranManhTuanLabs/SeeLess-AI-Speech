# 🏗️ SeeLess AI Speech — Architecture Document

**Version:** 0.9.12-FreePlan-Stable-Release-OK  
**versionCode:** 40  
**Status:** Canonical architecture aligned to **actual source** (Icon2-v1 / docs-agent-handoff baseline)  
**Last Updated:** 2026-11-30  
**Document role:** Canonical architecture SOT (medium detail). Long-form twin: `ARCHITECTURE-old-chatGPT-initial.md`

**Conflict rule:** If this document and Kotlin/XML source disagree → **source is truth**; update this document after verification.

**Companion long-form narrative (same source truth, more prose):** `docs/ARCHITECTURE-old-chatGPT-initial.md`  
(Updated 2026-11-30 for 0.9.12; if conflict → source + this file.)

**Two-file rule (Manh 2026-12-02):** this file and
`ARCHITECTURE-old-chatGPT-initial.md` are BOTH maintained — every
architecture change goes in both files with the same content.

---

## PROJECT STATE CONNECTION

| Concern | Document |
|---------|----------|
| Runtime / product reality | `docs/PROJECT_STATE.md` |
| This architecture | `docs/ARCHITECTURE.md` (this file) |
| Executable tasks | `docs/TASK_QUEUE.md` |
| Agent entry | `docs/AGENT_HANDOFF.md` |
| Product context | `AI_CONTEXT.md` |
| Ops rules | `AGENTS.md` |
| Tree map | `docs/STRUCTURE_MAP.md` |
| Feature detail | `docs/FEATURES/*` |
| State machines | `docs/STATE_MACHINE/*` |
| Contracts | `docs/CONTRACTS/*` |

---

## Contents

1. Architecture Overview  
2. Architecture Principles  
3. High-Level System Architecture  
4. Application Module Architecture  
5. Module Responsibilities  
6. Main Application UX Architecture  
7. Text Model Architecture  
8. Capture Architecture  
9. Text Processing Architecture  
10. Bilingual Speech Architecture  
11. Action Orchestration Architecture  
12. Smart Bubble / Smart Sidebar Architecture  
13. Smart Bubble Lifecycle  
14. Playback Architecture  
15. Speech Provider Architecture  
16. Provider Capability Model  
17. Provider Resolver & Fallback  
18. AI Provider Architecture  
19. Expand Features Menu  
20. AI / API Configuration  
21. System Media Architecture  
22. Dynamic Island / OEM Architecture  
23. Foreground Playback Service  
24. Accessibility Shortcut Architecture  
25. Settings Architecture  
26. Application Lifecycle  
27. Permission Strategy  
28. Error Handling Architecture  
29. Security & Privacy  
30. Testing Architecture  
31. State Management  
32. Architecture Boundaries  
33. Future Extension Points  
34. Architecture Constraints  
35. Implementation Status (vs original phases)  
36. Current Architecture Status  
37. Related Documents  
38. Hard locks for future agents  

---

## 1. Architecture Overview

SeeLess AI Speech is a **lightweight Android speech orchestration layer**.

It is **not**:

- a monolithic TTS engine product  
- a note / History library app  
- a full AI assistant / chat head  
- an OEM Quick Ball clone that depends on proprietary APIs  

**Core responsibility:**

```text
Capture text
    ↓
Normalize / session context (ActiveText)
    ↓
User action (or best-effort AutoSpeak when platform allows)
    ↓
SpeechProvider synthesizes audio
    ↓
PlaybackController owns session
    ↓
Smart Sidebar presents control surface
    ↓
User returns to original app when capture Activity finishes
```

**Primary daily experience (implemented):**

```text
User copies text in another app
    ↓
(optional) ClipboardChanged may refresh LatestClipboardSnapshot — best-effort
    ↓
User taps Smart Sidebar (action follows the bubble mode)
    ↓
Speak mode: ClipboardCaptureActivity gains focus briefly → getPrimaryClip() → ActiveText → Speak
Fast Read mode: focused capture → open Read Lite (no Speak, no main app)
    ↓
Activity finish() → return to prior app
    ↓
Sidebar stays available for Replay / Stop / further capture
```

**Product naming:**

- **Smart Bubble** = product concept (contextual speech control surface)  
- **Smart Sidebar** = current UI implementation (edge tab via `SmartSidebarOverlayManager`)  
- Do not treat “Bubble” as a Messenger-style permanent chat head  

---

## 2. Architecture Principles

### 2.1 Human Architect + AI Agents

The Human is Product Owner and Architect (vision, UX, priorities, final approval).

AI agents implement, test, research, and maintain docs. **Git / repository state is permanent memory**; chat is temporary.

Only **one** implementation agent should modify the codebase at a time (`AGENTS.md`).

### 2.2 Single Responsibility

| Layer | Responsibility |
|-------|----------------|
| Capture | Obtain text |
| Text processing | Normalize / prepare text |
| Action orchestration | Decide *what* to do with text (Speak, future AI actions) |
| AI Provider | Transform text only (optional) |
| Speech Provider | Synthesize audio |
| PlaybackController | Own playback session lifecycle |
| Smart Sidebar / Bubble | Contextual **presentation** + user commands |
| System media | MediaSession / OEM surfaces |

Layers must not absorb foreign responsibilities (e.g. overlay must not synthesize TTS).

### 2.3 Provider-First Architecture

SeeLess does **not** embed a single mandatory TTS engine.

Speech goes through `SpeechProvider`. Runtime Free Plan uses **Android system engines** discovered via `TextToSpeech.getEngines()` (Google TTS, Hayai, Sherpa package engines when installed, etc.).

Provider apps own voice packs and language data. SeeLess selects **engine package** and optional voice ids when Experiment is ON.

### 2.4 AI and Speech Are Separate

```text
AI Provider  →  text only
SpeechProvider → audio only
```

Basic Speak **must work without** AI. Summarize/Translate (when enabled) produce text that then enters the same speech pipeline.

---

## 3. High-Level System Architecture

```text
                         USER
                          │
            ┌─────────────┼─────────────┐
            ▼             ▼             ▼
     Clipboard path   Share/ProcessText   Speak tab (debug/manual)
            │             │             │
            └──────┬──────┴──────┬──────┘
                   ▼             ▼
         LatestClipboardSnapshot   ActiveTextHolder
                   │             │
                   │    (explicit consume / AutoSpeak path)
                   └──────┬──────┘
                          ▼
                  PlaybackController
                          │
                          ▼
               SpeechProvider (Android TTS + chunker)
                          │
              ┌───────────┼───────────┐
              ▼           ▼           ▼
            Audio    MediaSession   Session state
                          │
                          ▼
              SmartBubbleController
                          │
                          ▼
           SmartSidebarOverlayManager (WindowManager)
```


```mermaid
flowchart TD
  CS[Capture sources] --> CE[Capture pipeline]
  CE --> LS[LatestClipboardSnapshot]
  CE --> AT[ActiveTextHolder]
  LS -->|explicit consume / AutoSpeak path| AT
  AT --> PC[PlaybackController]
  PC --> SP[SpeechProvider / Android TTS]
  SP --> AU[Audio + MediaSession]
  AT --> SBC[SmartBubbleController]
  PC --> SBC
  SBC --> SSO[SmartSidebarOverlayManager]
```

**AI module is off the core path** unless a contextual action explicitly requests it.

---

## 4. Application Module Architecture

Actual Gradle modules (`android/settings.gradle.kts`):

```text
android/
├── app                 # UI, wiring, capture Activities, entitlement DEV
├── core                # Domain models, policies
├── capture             # Clipboard monitor, TextCaptureEngine, normalizer
├── overlay             # SmartBubbleController, SmartSidebarOverlayManager
├── playback            # PlaybackController, MediaSession, FGS
├── providers-api       # SpeechProvider contracts
├── providers-android   # System TTS discovery + speak + chunker
├── providers-local     # Stub / future offline
├── providers-cloud     # Stub / future cloud
├── ai                  # Optional text actions
└── common              # Shared utilities only
```

Architectural **boundaries** matter more than package spelling; do not collapse modules without PO approval.

---

## 5. Module Responsibilities

### 5.1 `:app`

- `SeeLessApp` — wires holders, monitors, bubble, playback, theme, entitlement  
- Compose: Home, Read, Speak, Voices, Settings, Plan  
- `ClipboardCaptureActivity` — **transient focused** clipboard read  
- `TextCaptureEntryActivity` — Share / ProcessText headless entry  
- `AppFeaturePreferences` — SharedPreferences persistence  
- `DevTestEntitlementSource` — DEBUG-only Free/Plus/Pro simulation  

Does **not** embed TTS synthesis logic.

### 5.2 `:core`

Domain, minimal Android:

- `ActiveText`, `ActiveTextHolder` / `InMemoryActiveTextHolder`  
- `LatestClipboardSnapshot`  
- `SpeechSessionState`, `PlaybackCommand`, `PlaybackEvent`  
- Capture source enums / domain results  

### 5.3 `:capture`

- `TextCaptureEngine`, `ClipboardSessionMonitor`, `ClipboardTextCapture`, `TextNormalizer`  
- No UI; no playback ownership  

### 5.4 `:overlay`

- `SmartBubbleController` — maps ActiveText + playback → presentation; **tap → capture callback**  
- `SmartSidebarOverlayManager` — WindowManager overlay, dock, hit padding, expand menu  
- Does **not** call TTS or AI providers directly  

### 5.5 `:playback`

- `PlaybackController` — play / pause / resume / stop / completion  
- MediaSession + foreground service for ongoing speech  
- **Seek is NOT implemented** (do not fake UI as working Seek)  

### 5.6 `:providers-api`

SpeechProvider interface, resolver contracts, capability models.

### 5.7 `:providers-android`

- `AndroidTtsEngineDiscovery` — `TextToSpeech.getEngines()`  
- `AndroidTtsSpeechProvider` / engine binding by package  
- `TtsTextChunker` — long text under `getMaxSpeechInputLength()`  

### 5.8–5.10 `:providers-local`, `:providers-cloud`, `:ai`

Present for extension; **not required** for Free Plan core speech. Cloud/AI production paths are foundation/docs, not full product features.

### 5.11 `:common`

Small shared utilities only — not a business-logic dump.

### 5.12 `:reader` — shared RSVP reading engine (Fast Read)

Pure Kotlin, no Android APIs (`RsvpEngine` + `TokenIndexMap` +
`WordPlayer`, ported from TransPeek-Windows `feature/wordplayer-tokenize`).
One engine drives two surfaces — **Read Full** (in-app `ReadScreen`) and
**Read Lite** (overlay panel) — each with its own `ReaderViewModel` over
one shared `ReaderSettingsStore` (speed, font size, chunk size, style,
around-text, Reader speaker). Content (`ReaderContent`), controls
(`ReaderControls`) and settings (`ReaderSettingsPanel`) are shared
composables; the surfaces differ only in layout (Lite compact, Full
shows all). Reader settings are in-memory only (not persisted across
restarts). Settled defaults: speed 236 WPM (range 50–2000), Focus font size
28sp (range 14–72sp), Context size 40% of the focus size (Mac options
25/30/35/40/50/60/75/100), chunk size in words per slide (slider 1–6),
style Focus, around-text on, Reader speaker off. Lite panel theme: it already
follows the app theme (System/Light/Dark) — the panel is wrapped in
SeeLessTheme and uses MaterialTheme.colorScheme colors (Manh observed it
live 2026-12-02); no separate light-theme work needed.
Details + settled names → `docs/FEATURES/FAST_READ.md`.
Round #4 (2026-12-02, branch `feature/lite-overlay-improvements`):
four styles — Focus 1, Focus 2 (default), Basic 1, Basic 2 ("RSVP" stays
the engine name; "Focus" is the display label). The centre gesture loop's
horizontal swipe is scrub only (no sentence jump): the pointer steps with
the finger (Focus ~1 word per 10px, Basic 1 line per 50dp, remainder
carries over), the voice pauses during the drag, the control row shows
the process bar, and release resumes only if it was playing. A failed
phrase is retried once, then the player steps exactly one phrase (never
a whole line); stale TTS callbacks are fenced by utteranceId. One voice
works both ways: Speak starting pauses the reader
(`SeeLessApp.pauseReaders()`).
Round #5 (2026-12-02, branch `feature/lite-overlay-improvements`,
live test of Build #70): scrub direction reversed — drag right is
forward, drag left is back (the page-turn direction felt backwards);
the stepping is a pure function (`scrubSteps`) with a unit test.
Focus 1 playing around-text is 3 lines each side (was 2); Focus 1
paused around-text is the whole document around the slide (was capped
at 20 words each side, which showed as 4–5 lines). Paused Focus 1: a
vertical drag starting on the centred chunk resizes the font (the chunk
reports its Y range to the gesture loop; a drag starting on the
around-text scrolls it). Focus 2 long-press menu fixed: the word tap
detector no longer consumes the press — correct, but at the wrong
layer (the system toolbar never appears here at all); round #6
replaced it with the app's own menu, and round C replaced
`SelectionContainer` with the reader's own selection tracking (below).
Round #6 (2026-12-03, branch `feature/lite-overlay-improvements`,
Manh approved 00:04): settings "Font size" renamed "Focus font size" +
new "Context size" slider (around-text as a % of the focus size, Mac
options, default 40% — replaces focus−8sp); showContext defaults to on.
Focus 1 paused keeps the focus line centred between the two
around-texts while scrubbing (the `FocusWithContext` column scrolls to
follow the chunk). Lite topbar gains an open-main-app button left of
the Settings gear (opens the main app straight to the Read tab). The selection menu is now the app's own: the system
menu never appears (the overlay window has no DecorView, so the
floating ActionMode is never created; Compose's toolbar has only
Copy/Select All, no Translate) — a custom `TextToolbar`
(`ReaderTextToolbar` + `ReaderSelectionMenuHost`) draws it: menu row
icons only in both — Translate + Copy + Select All icons + ⋮ →
Share / Search the web (icon + text) on both surfaces. Select All
selects the whole passage in one tap. The same layering forces
Translate to hide the panel: the Translate popup is a dialog-themed
normal Activity, so it opens under the overlay and can never float
above it — the panel hides on Translate and returns only by the 6 s
timer + bubble tap (Android gives no signal for when the user closes
the popup; a trampoline to detect the close was rejected as fragile
across Android versions/OEMs). Round C (2026-12-03): the selection itself is now
the reader's own — long-press + drag tracked in `WordSelectableText`
(word-snapped, text captured while alive, highlight drawn per line);
no `SelectionContainer`, no clipboard readback (the Compose
copy-readback died 18/18 on device: the selection was dead at tap time
while the menu stayed up, and the Text never left composition).
Celebration on finish: Full shows the
congratulations line + hand-drawn Canvas party-popper confetti + a 6-platform
share row above the progress bar; Lite shows congratulations + confetti
for ~6 s, then exits (bubble stays). The congratulations line is a
turmeric pill with white text on both surfaces (Manh 2026-12-03). Real word count + elapsed time
come from `ReaderViewModel` (wall-clock from first play to
`player.finished`); the text/URLs are pure functions in
`ReaderCelebration.kt` (Mac formats, SeeLess name + repo link).
Confetti is hand-drawn on Canvas (`CelebrationAnimation` in
`ReaderCelebrationUi.kt`): one 3 s upward burst — gold 5-point stars
~15%, streamers ~18%, circles/rectangles; particles rotate, fall with
gravity, fade out (Mac recipe). No dependency, no asset file (Lottie
was dropped 2026-12-03 — it was confirmed as the trigger of the CI
lifecycle failure, Builds #83/#84/#93).

---

## 6. Main Application UX Architecture

Tabs (Compose + HorizontalPager where implemented):

```text
Home · Read · Speak · Voices · Settings
(+ Plan route from Home / navigation)
```

- **Home:** product identity, Quick Start, permission / Google TTS requirement panels, Discover, support  
- **Read:** full RSVP reader (**Read Full**) — same engine + settings as the Lite panel (`docs/FEATURES/FAST_READ.md`)  
- **Speak:** manual/debug surface (not the primary capture path)  
- **Voices:** engine selection, Experiment voices, rate/pitch/volume, provider download help  
- **Settings:** theme, Bubble appearance, Privacy, About, DEV tools  
- **Plan:** visual Free/Plus/Pro (not Play Billing)  

Floating bottom navigation is a **single layer** over theme background (no white slab).

UI language may be EN/VI; domain logic must not depend on UI locale strings for engine identity (use package names).

---

## 7. Text Model Architecture

There is **no** core History / Saved Text library.

```text
Capture event / focused read / Share / ProcessText / Speak input
        ↓
LatestClipboardSnapshot   ← observation cache only
        ↓ (explicit promote / AutoSpeak path)
ActiveText                ← current speech session text
        ↓
Playback / Bubble presentation
```

| | LatestClipboardSnapshot | ActiveText |
|--|-------------------------|------------|
| Role | Cache of latest usable clipboard text | Speech session context |
| AutoSpeak OFF | May update | Unchanged until explicit capture |
| Consume | `consume()` clears after use | Replaced on new session |
| Persistence | Memory only | Memory only |

---

## 8. Capture Architecture

### 8.1 Capture sources (implemented)

1. **Focused clipboard** — `ClipboardCaptureActivity` (Bubble tap / Capture Now / AutoSpeak candidate)  
2. **Share / ProcessText** — `TextCaptureEntryActivity` → ActiveText → Speak → `finish()`  
3. **Speak tab** — manual/debug entry  
4. **ClipboardChanged listener** — may refresh snapshot when OS delivers events (**not** guaranteed)

### 8.2 Clipboard restrictions (platform — not a product bug)

Android/OEM may:

- block `getPrimaryClip()` without focus  
- omit `OnPrimaryClipChanged` while process is background  

**Canonical speak path:** focused Activity.  

**Forbidden by architecture:** continuous polling, Accessibility-as-clipboard-reader for AutoSpeak, OEM clipboard hacks, FGS used only to “unlock” clipboard.

### 8.3 AutoSpeak (0.9.12 actual)

- Preference exists (default ON in prefs) but behavior is **best-effort**  
- When event delivered + AutoSpeak ON → same focused capture pipeline  
- When OS does not deliver event → **no automatic action**  

---

## 9. Text Processing Architecture

Implemented lightly:

```text
raw text → TextNormalizer (trim, newline normalize) → usable check → ActiveText / snapshot
```

Long-form speech uses **`TtsTextChunker`** at provider layer (not by truncating ActiveText).

Full bilingual segmentation pipeline remains a **research/future** direction (`docs/RESEARCH/AUTO_DETECT_LANGUAGE.md`); do not claim full mixed-language segmenter as done.

---

## 10. Bilingual Speech Architecture

- App targets EN + VI UX and voice Experiment selectors  
- Engine/voice selection via Android TTS voice list when Experiment ON  
- Experiment OFF → Default / auto-pick; clears manual VI/EN ids  
- Provider switch clears stale voice ids  

Do not implement a separate SeeLess voice database that duplicates provider catalogs.

---

## 11. Action Orchestration Architecture

```text
ActiveText
    ↓
User / system action
    ├── Speak (core — implemented)
    ├── Capture Clipboard Now (implemented)
    ├── Replay / Stop (implemented)
    ├── Translate + Speak (menu slot; incomplete — feature flag)
    └── Summarize + Speak (menu slot; incomplete — feature flag)
```

Incomplete AI actions must not be removed from the **architecture slot list**; they may be hidden by `SHOW_INCOMPLETE_AI_MENU`.

---

## 12. Smart Bubble / Smart Sidebar Architecture

### 12.1 Product vs implementation

- **Smart Bubble** = product name for the contextual control surface  
- **Implementation** = edge **Smart Sidebar** (`SmartSidebarOverlayManager`) + `SmartBubbleController`  

Not:

- Android system Bubble API product  
- OEM Quick Ball SDK dependency  
- permanent chat-head assistant  

### 12.2 Interaction (M1 semantic — locked)

| Input | Behavior |
|-------|----------|
| Primary **tap** | Capture in the current bubble mode: Speak mode → Capture Clipboard Now → ActiveText → Speak from start; Fast Read mode → focused capture → open Read Lite (no Speak, no main app) |
| Long-press | Expand Features Menu |
| Menu STOP | Stop playback (same controller as Speak tab) |
| Menu Replay | Replay current ActiveText if valid |
| Drag + release | `snapToEdge` dock |

**Primary tap is never Pause/Resume.**

### 12.3 Docking (DockRestore — source)

- Edge metrics: maximum / real display metrics suitable for `TYPE_APPLICATION_OVERLAY`  
- `snapToEdge` pins X to left/right edge  
- EdgeIdle uses **width shrink**, not negative-X retract as design  
- **No `FLAG_LAYOUT_NO_LIMITS`** (status/nav flash regression)  
- **`HIT_PADDING_DP = 28`**: window wider than visual tab for touch  
- **`TAB_WIDTH_DP = 36`**, height ~120–136 dp  
- Rotation: reseeds preferred edge → snap  

### 12.4 Appearance

Shared Bubble/Sidebar presets (Blue / Purple / Pearl / Dark), opacity, optional user auto-rotate — via preferences + overlay resolver.  
`DEV_VISUAL_TRIAL_ENABLED = false` (trial architecture retained, runtime off).

### 12.5 Two positions (concept — future, not implemented)

1. **Edge sidebar (current):** the bubble lives docked at the screen edge
   (half-peek, `EdgeIdle`); 3s after the last touch it auto-tucks back to
   the half-peek (tuck, not hide). Closing the expand menu also schedules
   the 3s tuck.
2. **Free bubble (future):** if the user drags the bubble off the sidebar
   it becomes a free bubble (no longer tucks to the edge); dragging it back
   to the edge tucks it into the sidebar again. Concept only — no code.

Times: auto-tuck 3s after no touch; menu stays ~2s after a mode-toggle
tap (then closes); the 8-minute auto-hide is deleted (`IdleReadyTimeout`
removed, not just disabled). Expand-menu labels (round #2): "Use Bubble
For: Speak / Fast Read" (mode toggle, first row — shares the setting with
Settings); Capture row "Speak From Clipboard" / "Read From Clipboard"
(opposite of the tap mode; icons kept). Implementation:
`SmartSidebarOverlayManager` (WindowManager surface) +
`SmartBubbleController` (state mapping + commands); states
`Hidden / EdgeIdle / Active / Expanded` — see
`docs/FEATURES/SMART_BUBBLE.md` and `docs/FEATURES/SMART_SIDEBAR.md`.

---

## 13. Smart Bubble Lifecycle

### Presentation vs playback (separate)

```text
Presentation (UI):   Hidden | EdgeIdle | Active | Expanded
Playback:            Idle | Preparing | Playing | Paused | Completed | Stopped | Error
```

**Invariant:** Playing or Paused → presentation treated as **Active (docked)**.

Hiding the overlay must **not** stop audio by itself.

### Idle timeout

- Removed 2026-12-01 (Manh decision): no auto-hide — the bubble stays available as a capture entry until the user hides it.

---

## 14. Playback Architecture

### 14.1 Responsibilities (`PlaybackController`)

- Accept commands: play ActiveText, pause, resume, stop  
- Drive SpeechProvider  
- Emit session state / events  
- Integrate MediaSession  

### 14.2 Independence

- Playback continues when UI is not focused  
- Overlay is not the owner of audio  
- Completion returns session toward Idle/Ready semantics without requiring a full app reopen  

### 14.3 Long text

```text
ActiveText (full string kept)
    → SpeechProvider.speak
    → TtsTextChunker under max input length
    → sequential QUEUE utterances
```

UI may preview shorter text; **spoken content is not truncated** by UI preview.

---

## 15. Speech Provider Architecture

- Abstraction: `SpeechProvider`  
- Android implementation binds **engine package** explicitly  
- Usable requires successful engine init, not merely package installed  
- Ranking / Auto selection via resolver  

### 15.1 Settled design — Engines, two drivers, word-sync (Manh 2026-12-04)

This is the app's speech architecture, following the Mac/SwiftRead direction
(Mac: one `RSVPEngine` + word-sync highlight; SwiftRead: RSVP engine +
word-level timing + cloud timepoints). Three layers, verified against the
real code (`:reader`, `:providers-api`, `:providers-android`):

**Engines — one abstraction, many engines.** `SpeechProvider`
(`:providers-api`) is voice synthesis only, not an AI abstraction. Behind
it: `:providers-android` (system Android TTS via
`AndroidTtsSpeechProvider`, Google engine via
`GoogleEngineTtsSpeechProvider`, discovered and ranked by
`AndroidTtsEngineDiscovery` + resolver), `:providers-local`,
`:providers-cloud`. Swapping engines never touches the reading code.

**WordPlayer — one shared word pointer, two drivers.**
`WordPlayer` (`:reader`, pure Kotlin, ported from TransPeek-Windows
`IWordPlayer`, which follows the Mac design) keeps one shared
`currentWordIndex` and two drivers behind it: a timer driver
(`WordPlayerClock`, WPM clock — silent reading) and a speech driver
(`WordPlayerSpeaker`, TTS). `ReaderViewModel` owns a
`DefaultWordPlayer(scope, clock, speaker)`; Read Full and Read Lite share
the same player design, each with its own ViewModel.

**Word-sync — the voice drives the highlight.** The speech driver reports
word timing as `rangeStarts` (`RangeStart`: utteranceId + char span inside
the utterance). Chain: Android `TextToSpeech.onRangeStart` →
`AndroidTtsSpeechProvider` forwards it to `SpeakListener.onRangeStart` →
`SpeechProviderSpeaker` emits a `RangeStart` → `WordPlayer` advances
`currentWordIndex` → the highlight follows the voice. `TokenIndexMap`
maps char spans to word indices (ported from the Mac/Windows tokenize
work; the char-span mapping is the Android `onRangeStart` addition). When
an engine fires no ranges, the player falls back to the timer — never
fabricate ranges or estimate word timing.

**Auto-switch (open).** The contracts already carry one language tag per
phrase (`WordPlayerInput.languageTag`,
`WordPlayerSpeaker.speak(..., languageTag)`), so per-segment voice
switching needs no contract change — only the segmenter that decides the
language per word/segment is missing. Research scheduled 2026-12-07:
read the Mac `LanguageSegmenter` + `speakSegmentsWithWordTracking`
(branch `feature/auto-switch-highlight`) and assess Android feasibility
(see `docs/TASK_QUEUE.md`, Monday batch).

---



### Voice Experiment (preference gate)

- `voiceExperimentEnabled` default **OFF**
- OFF → clear VI/EN manual voice ids; speak uses Default / Auto-pick
- ON → manual VI/EN dropdowns allowed
- Turning OFF must **not** reset rate / pitch / volume / language / provider

## 16. Provider Capability Model

Capabilities are derived from discovered engines and runtime init success.

UI surfaces:

- Provider list / Auto  
- Manage voices / Open app / App info (intents into provider or system settings)  

SeeLess does **not** own provider voice download UIs.

---

## 17. Provider Resolver & Fallback

- Auto mode ranks usable engines (Google preferred when available — see ranking tests/source)  
- Manual mode persists selected package  
- Fallback when preferred engine fails init  

Exact ranking constants live in source tests (`EngineRankingTest` et al.).

---

## 18. AI Provider Architecture

- Module `:ai` returns **text**  
- Not required for Speak  
- Menu actions Translate/Summarize are **incomplete** product features  

---

## 19. Expand Features Menu

**Locked order:**

1. "Use Bubble For: Speak / Fast Read" (mode toggle, first row — shares the setting with Settings)  
2. "Speak From Clipboard" / "Read From Clipboard" (Capture row — opposite of the tap mode)  
3. STOP  
4. Replay  
5. Translate + Speak *(flag-gated)*  
6. Summarize + Speak *(flag-gated)*  
7. Hide sidebar  
8. Open AI Speech  

Do not reorder casually. Do not delete slots for incomplete features.

Planned slot (deferred, not in the locked order yet): **"OCR Screen Translate"**
— tap it in the Smart Sidebar / expand menu → the menu hides → the app
captures the current screen itself, OCRs it, translates it, and overlays
the translated text **in place, replacing the original text on screen at
its own position**, exactly like Google Lens screen translate (Manh
2026-12-04). Full spec → `docs/TASK_QUEUE.md` (`FEAT-OCR-SCREEN`).

---

## 20. AI / API Configuration

- Optional Google Cloud TTS key storage exists as preference foundation  
- Production cloud speak is **not** Free Plan core  
- See `docs/CLOUD_TTS_ARCHITECTURE.md` for future design only  

---

## 21. System Media Architecture

- MediaSession exposes play/pause/stop to system UI where wired  
- Seek **not** implemented — do not advertise as working  

---

## 22. Dynamic Island / OEM Architecture

SeeLess uses **standard overlay APIs**. It does not depend on OEM exclusive Island/Quick Ball APIs. Visual inspiration (edge tab) is UX only.

---

## 23. Foreground Playback Service

FGS supports ongoing media/speech while app is backgrounded.  
It is **not** a clipboard unlock mechanism.

---

## 24. Accessibility Shortcut Architecture

The Accessibility Service exists as a narrow stub (`SeeLessAccessibilityService`): `eventTypes = 0` (no screen monitoring), empty event handler, no UI trigger wired to it — it is not a working entry point. **Accessibility is not** the clipboard capture architecture for AutoSpeak, and clipboard reading via Accessibility is forbidden. Do not expand into screen-reader capture without PO decision.

---


### Entitlement foundation (DEV)

```text
DevTestEntitlementSource → EntitlementResolver → FREE | PLUS | PRO
```

- **Not** Google Play Billing
- Plan UI is presentation + DEV gates
- Appearance / DEV visual trial / user auto-rotate / paid plan are **separate** concepts
- `DEV_VISUAL_TRIAL_ENABLED = false` in overlay

## 25. Settings Architecture

Preferences in `AppFeaturePreferences`:

- Master Active ON/OFF  
- Smart Bubble enabled  
- Use Bubble For: Speak / Fast Read (shared with the expand-menu toggle row)  
- AutoSpeak  
- Theme: System / Light / Dark / Pure Dark  
- DEV Custom Background HEX (Dark page background override only)  
- TTS mode Auto/Manual + package  
- Voice experiment + VI/EN voice names  
- Rate / pitch / volume  
- Bubble appearance  
- DEV paid entitlement simulation  

Themes: Pure Dark = Dark surfaces + background `#000000` only. Custom Background is **not** a fifth user theme.

**Official UX/UI color baseline:** Homecolors → **HomeUX-PureDark** (single source `Theme.kt`).

| Theme | Page background | Surfaces / purple / chips / nav |
|-------|-----------------|----------------------------------|
| Light | `#F0F0F0` | Material3 baseline (Homecolors) |
| Dark | `#252628` | Material3 baseline (Homecolors) |
| Pure Dark | `#000000` | **Same as Dark** (background override only) |
| System | follows OS Light/Dark | not a fourth palette |

| Role | Notes |
|------|--------|
| primary / primaryContainer / secondaryContainer | Selected chips, buttons, nav indicator |
| tertiaryContainer `#3E2F61` | Enable Smart Bubble permission panel — **same Light + Dark** |
| onTertiaryContainer | Panel header/body text |
| Enable permission button | primary / onPrimary — locked |

Plan visual hierarchy only: Free neutral; Plus + Pro highlighted (not billing).
Pure Dark **must not** flatten cards/text/accents into pure black.

---

## 26. Application Lifecycle

- `SeeLessApp.onCreate` wires core graph  
- Theme / custom dark bg exposed as StateFlow to Compose  
- Overlay lifecycle independent of MainActivity visibility once permission granted  
- Capture Activities are short-lived and finish after work  

---

## 27. Permission Strategy

- **Overlay** — required for Sidebar  
- **Notifications** — as required by FGS/media on modern Android  
- Clipboard — no special “always read” permission; focus rules apply  
- Do not request Accessibility for core capture  

Home shows **Google Text-to-Speech Required** when `com.google.android.tts` is missing.

---

## 28. Error Handling Architecture

- Domain `DomainResult` / provider errors surface to UI without crashing on missing engines  
- Capture failures (blocked/empty) must not corrupt ActiveText with silent wrong text  
- Prefer explicit failure paths over fake success  

---

## 29. Security & Privacy

- No continuous clipboard storage / History library  
- On-device TTS by default  
- No Accessibility abuse for capture  
- Privacy copy: `docs/PRIVACY.md`, store wording: `docs/PLAY_STORE_READINESS.md`  

---

## 30. Testing Architecture

Gates must stay separate:

| Gate | Meaning |
|------|---------|
| SOURCE | Static consistency |
| PREBUILD | Early Gradle when env allows |
| APK_BUILD | Mac `assembleDebug` BUILD SUCCESSFUL |
| DEVICE_TEST | Xiaomi (or target) evidence |

Sandbox may report `PREBUILD=ENV_UNAVAILABLE`. That is not SOURCE failure.

---

## 31. State Management

- ActiveTextHolder + StateFlow patterns for UI  
- Preferences for durable user settings  
- Overlay state derived from ActiveText + playback — presentation not a second playback owner  

---

## 32. Architecture Boundaries

**Must not:**

- Overlay owns TTS  
- AI owns audio  
- ClipboardChanged auto-Speak when AutoSpeak OFF  
- Primary Bubble tap = Pause  
- Polling clipboard daemon  
- Fake Seek  
- History as core product  

---

## 33. Future Extension Points

| Item | Status |
|------|--------|
| Two-position Smart Bubble (edge sidebar ↔ free bubble) | Concept only (§12.5), not implemented |
| Cloud TTS production | Documented foundation |
| Play Billing | DEV entitlement only |
| Full bilingual segmenter | Research |
| OCR Screen Translate (Lens-style in-place overlay) | Deferred — spec in TASK_QUEUE (`FEAT-OCR-SCREEN`); capture → OCR → translate → overlay translated text at the original text position |
| 8-minute auto-hide | Deleted 2026-12-01 (`IdleReadyTimeout` removed, not just disabled); re-enabling is a product decision |
| Translate / Summarize | Menu slots, incomplete |

---

## 34. Architecture Constraints

1. Provider-first TTS  
2. Focused clipboard for reliable read  
3. AutoSpeak best-effort only  
4. UI freeze declared for the 0.9.12 baseline; owner-approved feature rounds since (RSVP, Lite improvements) are exceptions decided by the owner, not silent scope creep  
5. Adaptive icon: inset FG, masters under `assets/icon/` (ICON2 content)  
6. One implementation agent at a time  

---

## 35. Implementation Status (vs original phase story)

Original docs described Phase 0–7 planning. **Product baseline is now 0.9.12 Free Plan source.**

| Area | Status |
|------|--------|
| Module skeleton | Done |
| Domain + contracts | Done |
| Focused capture M1 | Done (historical Xiaomi PASS on 0.8.4 path) |
| AutoSpeak M2 simple | Best-effort implemented |
| Sidebar overlay | Done |
| Android TTS + chunker | Done |
| Themes Pure Dark + Custom BG DEV | Done |
| Play Billing / Cloud production | Not done |
| Full 0.9.12 APK_BUILD + DEVICE_TEST on Icon2 tree | **NOT_RUN / NOT_STARTED** as of handoff |

---

## 36. Current Architecture Status

```text
versionName: 0.9.12-FreePlan-Stable-Release-OK
versionCode: 40
Role: Stable SOURCE baseline for release preparation
Play published: NO
```

Primary next work is **release path** (Mac APK, Xiaomi regression, Play checklist) — not architecture redesign.

---

## 37. Related Documents

- `docs/AGENT_HANDOFF.md`  
- `docs/PROJECT_STATE.md`  
- `docs/TASK_QUEUE.md`  
- `docs/FEATURES/SMART_BUBBLE.md`, `SMART_SIDEBAR.md`, `TEXT_CAPTURE.md`  
- `docs/STATE_MACHINE/*`  
- `docs/CONTRACTS/*`  
- `docs/DESIGN_SYSTEM/ICON_GUIDELINE.md`  
- `docs/PLAY_STORE_READINESS.md`  

---

## 38. Hard locks for future agents

1. Do not reintroduce `FLAG_LAYOUT_NO_LIMITS` for peek  
2. Do not use negative-X retract as the docking design of record  
3. Do not treat ClipboardChanged as guaranteed payload  
4. Do not make Bubble primary tap = Pause/Resume  
5. Do not implement fake Seek  
6. Do not merge AI Provider into SpeechProvider  
7. Do not invent History / Saved Text libraries  
8. Do not use full-bleed master artwork as adaptive foreground  
9. Prefer updating **this document** when behavior changes — after source verification  

---

*End of architecture document.*
