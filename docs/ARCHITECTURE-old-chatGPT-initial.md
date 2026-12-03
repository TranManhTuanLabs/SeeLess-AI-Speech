# 🏗️ SeeLess AI Speech — Architecture Document (Detailed Narrative)

**Two-file rule (Manh 2026-12-02):** this file and
`ARCHITECTURE.md` are BOTH maintained — every architecture change goes in
both files with the same content.

**Version:** 0.9.12-FreePlan-Stable-Release-OK  
**versionCode:** 40  
**Status:** Detailed narrative architecture — **source-aligned (2026-11-30)**  
**Origin:** ChatGPT initial design structure (kept for depth and section coverage)  
**Last Updated:** 2026-11-30  

**How to use this file vs `docs/ARCHITECTURE.md`:**
- `docs/ARCHITECTURE.md` = **canonical short/medium SOT** for agents (must match source; prefer for handoff).
- **This file** = **long-form narrative** (same product truth). When a claim here conflicts with Kotlin/XML source → **source wins**; correct this file.

**Conflict rule:** Source code is truth. Do not “fix” source to match outdated wording in this document.

**Related:** `docs/PROJECT_STATE.md`, `docs/AGENT_HANDOFF.md`, `AI_CONTEXT.md`, `AGENTS.md`

⸻

PROJECT STATE CONNECTION

Runtime state:

docs/PROJECT_STATE.md

Architecture SOT (prefer for quick agent entry):

docs/ARCHITECTURE.md

This long-form narrative (same truth, more prose):

docs/ARCHITECTURE-old-chatGPT-initial.md

Task execution:

docs/TASK_QUEUE.md

Product context:

AI_CONTEXT.md

Important architecture decisions:

docs/ADR/

Technical contracts:

docs/CONTRACTS/

Contents

1. Architecture Overview
2. Architecture Principles
  • 2.1 Human Architect + AI Agents
  • 2.2 Single Responsibility
  • 2.3 Provider-First Architecture
  • 2.4 AI and Speech Are Separate
3. High-Level System Architecture
4. Application Module Architecture
5. Module Responsibilities
  • 5.1 :app
  • 5.2 :core
  • 5.3 :capture
  • 5.4 :overlay
  • 5.5 :playback
  • 5.6 :providers-api
  • 5.7 :providers-android
  • 5.8 :providers-local
  • 5.9 :providers-cloud
  • 5.10 :ai
  • 5.11 :common
  • 5.12 :reader
6. Main Application UX Architecture
7. Text Model Architecture
8. Capture Architecture
  • 8.1 Capture Priority
  • 8.2 Clipboard Restrictions
9. Text Processing Architecture
10. Bilingual Speech Architecture
11. Action Orchestration Architecture
12. Smart Bubble Architecture

• 12.1 Bubble Interaction

13. Smart Bubble Lifecycle

• 13.1 ActiveText and Smart Bubble Session

14. Playback Architecture

• 14.1 Playback Responsibilities
• 14.2 Playback Independence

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

• Inline Speak

34. Architecture Constraints
35. Implementation Phasing
36. Current Architecture Status
37. Related Documents
-----
1. Architecture Overview

SeeLess AI Speech is a lightweight Android speech orchestration layer.

The application does not attempt to become a monolithic TTS engine, reader, note application, or AI application.

Its core responsibility is:

Capture text
    ↓
Process text
    ↓
Choose an action
    ↓
Convert text to speech
    ↓
Control playback
    ↓
Return the user to their original activity

The primary experience (M1 / current Free Plan — **source truth**):

User sees text in another app
      ↓
Copy text  (may update LatestClipboardSnapshot when platform delivers clip_changed)
      ↓
Tap Smart Bubble / Smart Sidebar   OR   Share / ProcessText
      ↓
Focused ClipboardCaptureActivity (when needed) → getPrimaryClip with focus
      ↓
ActiveText updated
      ↓
Speak (PlaybackController → SpeechProvider)
      ↓
Sidebar edge-docks (Playing/Paused → Docked invariant)
      ↓
Playback continues independently (MediaSession / FGS as required)
      ↓
Speech ends → Idle / Ready
      ↓
Replay available via **menu / explicit control** (primary Bubble **tap is NOT Replay**)
      ↓
No auto-hide: the 8-minute Idle/Ready auto-hide was **deleted** 2026-12-01
(`IdleReadyTimeout` removed, not just disabled) — the Bubble stays
available as a capture entry until the user hides it.

**Primary Bubble / Sidebar tap (locked):**
Capture in the current bubble mode — Speak mode: Capture Clipboard Now →
consume LatestClipboardSnapshot or focused read → ActiveText → Speak from
start; Fast Read mode: focused capture → open Read Lite (no Speak, no
main app). **Not** Pause / Resume / Replay.

⸻

2. Architecture Principles

2.1 Human Architect + AI Agents

The Human is the Product Owner and Architect.

The Human owns:

* Product vision
* UX decisions
* Architecture decisions
* Priorities
* Trade-offs
* Final approval

AI Agents are rotating developers/researchers.

Agents may:

* Implement features
* Write tests
* Research technical behavior
* Maintain documentation
* Review existing implementation
* Fix bugs

Git is the source of truth for code and history.

Documentation is the external memory of the project.

⸻

2.2 Single Responsibility

Each major layer has one primary responsibility.

Capture
    → obtain text
Text Processing
    → prepare and understand text
Action Orchestration
    → determine what should happen to the text
AI Provider
    → transform text using AI
Speech Provider
    → synthesize speech
PlaybackController
    → control playback
Smart Bubble
    → provide contextual UI
System Media
    → expose playback to Android/OEM system surfaces

Layers must not absorb responsibilities belonging to other layers.

⸻

2.3 Provider-First Architecture

The application does not own a single mandatory TTS engine.

Speech is provided through a SpeechProvider abstraction.

Possible providers include:

* Android System TTS
* Google TTS
* Local/offline engines
* Sherpa-ONNX
* Hayai
* Cloud speech providers
* Other compatible engines

The core UX must remain independent of the selected provider.

⸻

2.4 AI and Speech Are Separate

AI processing and speech synthesis are intentionally separate systems.

AI Provider
    ↓
Text result
    ↓
Speech Provider
    ↓
Audio

An AI API must not be required to generate speech audio when the existing speech architecture can synthesize the resulting text.

For example:

Summarize + Speak
        ↓
AI Provider
        ↓
Summary Text
        ↓
SpeechProvider
        ↓
PlaybackController

The AI API is responsible for the summary.

The existing speech system is responsible for speaking it.

This separation also allows the application to use AI features without unnecessarily consuming AI voice/audio resources.

⸻

3. High-Level System Architecture

                              USER
                               │
                               ▼
                       Text Capture Layer
                               │
                               ▼
                         Active Text
                               │
                               ▼
                    Text Processing Pipeline
                               │
                     ┌─────────┴─────────┐
                     │                   │
                     ▼                   ▼
              Direct Speech         Contextual Action
                     │                   │
                     │          ┌────────┼────────┐
                     │          │        │        │
                     │       Translate Summarize OCR (future)
                     │          │        │        │
                     │          └────────┼────────┘
                     │                   │
                     │              Text Result
                     │                   │
                     └─────────┬─────────┘
                               ▼
                       Language Processing
                               │
                               ▼
                         SpeechProvider
                               │
                               ▼
                      PlaybackController
                               │
                ┌──────────────┼──────────────┐
                │              │              │
                ▼              ▼              ▼
             Audio         MediaSession   Playback State
                               │
                               ▼
                    Android / OEM System UI

Smart Bubble is a core product feature and the primary contextual interaction mechanism, connected to ActiveText and the playback session.

Text Capture
     ↓
Smart Bubble
     ↓
User Action
     ↓
Action Orchestration

The Bubble does not directly perform speech synthesis.

⸻

4. Application Module Architecture

Actual Gradle modules (`android/settings.gradle.kts`):

seeless-ai-speech/
├── app
├── core
├── common
├── capture
├── overlay
├── playback
├── providers-api
├── providers-android
├── providers-local
├── providers-cloud
├── ai
└── reader

The architectural boundaries are more important than the physical module names.

⸻

5. Module Responsibilities

5.1 :app

Application entry point and composition layer.

Responsibilities:

* Application startup
* Dependency injection
* Main navigation
* Settings UI
* Permission onboarding
* Connecting modules together
* Application-level lifecycle coordination

Does not contain core speech business logic.

⸻

5.2 :core

Domain and application-independent contracts.

May contain:

* Domain models
* Interfaces
* Domain events
* Text-processing abstractions
* Playback abstractions
* Action abstractions
* Shared business rules

The core should have no Android dependency where practical.

⸻

5.3 :capture

Responsible for receiving text from supported system entry points.

Primary source:

Clipboard

Secondary/future sources may include:

Process Text
Share
OCR
Other system entry points

Output:

CapturedText

Capture must not decide which TTS provider should be used.

Capture must not perform speech synthesis.

⸻

5.4 :overlay
The Smart Bubble overlay implements presentation and interaction; product ownership of contextual control remains with the Smart Bubble feature (not a decorative layer).

Responsibilities:

• Create and remove the floating overlay
• Render Floating state
• Render Docked state
• Handle position and edge snapping
• Handle drag gestures
• Handle tap / long-press interaction
• Display the Features Menu
• Transition between Bubble UI states
• Auto-tuck after 3s idle (tuck to half-peek, not hide); no auto-hide
• Request Replay / Pause / Resume actions from the appropriate controller

The overlay layer must not:

• synthesize speech
• directly select a SpeechProvider
• call an AI provider
• implement translation logic
• own audio playback
• implement MediaSession logic

Speech and playback requests must pass through the existing application architecture.

Smart Bubble
     ↓
Action / Speech Orchestration
     ↓
PlaybackController
     ↓
SpeechProvider
⸻

5.5 :playback

Responsible for playback orchestration.

Responsibilities include:

* Playback session
* Queue/segment sequencing
* Play
* Pause
* Resume
* Stop
* Completion
* Playback errors
* Coordinating speech output
* MediaSession integration
* Provider interaction

PlaybackController is the central playback boundary.

⸻

5.6 :providers-api

Defines provider contracts.

Primary contract:

SpeechProvider

Related models may include:

Voice
SpeakRequest
SpeakResult
ProviderCapabilities
ProviderError

All speech providers should conform to the same conceptual contract.

⸻

5.7 :providers-android

Initial speech implementation.

Phase 1:

Android TextToSpeech

This provides the baseline speech capability without requiring an external AI API.

⸻

5.8 :providers-local

Future local/offline speech providers.

Potential examples:

* Sherpa-ONNX
* Hayai
* Other compatible offline engines

These are optional extensions.

⸻

5.9 :providers-cloud

Future cloud speech providers.

Examples may include compatible cloud TTS services.

Cloud speech providers are optional and must not be required for the basic speech experience.

⸻

5.10 :ai

AI text-processing layer.

Potential actions:

* Summarize
* Translate
* Explain
* Rewrite
* Other contextual text transformations

The AI module returns text.

It does not own final speech playback.

Example:

AI Action
    ↓
AI Provider
    ↓
Text Result
    ↓
Speech Pipeline

The core speech experience must work without this module.

⸻

5.11 :common

Small genuinely shared utilities only.

common must not become a dumping ground for unrelated business logic.

5.12 :reader — shared RSVP reading engine (Fast Read)

Pure Kotlin, no Android APIs (`RsvpEngine` + `TokenIndexMap` +
`WordPlayer`, ported from TransPeek-Windows `feature/wordplayer-tokenize`).
One engine drives two surfaces — **Read Full** (in-app `ReadScreen`) and
**Read Lite** (overlay panel) — each with its own `ReaderViewModel` over
one shared `ReaderSettingsStore` (speed, font size, chunk size, style,
around-text, Reader speaker). Content (`ReaderContent`), controls
(`ReaderControls`) and settings (`ReaderSettingsPanel`) are shared
composables; the surfaces differ only in layout (Lite compact, Full
shows all). Reader settings are in-memory only (not persisted across
restarts). Settled defaults: speed 236 WPM (range 50–2000), font size
28sp (range 14–72sp), chunk size in words per slide (slider 1–6), style
Focus, around-text off, Reader speaker off. Lite panel theme: it already
follows the app theme (System/Light/Dark) — the panel is wrapped in
SeeLessTheme and uses MaterialTheme.colorScheme colors (Manh observed it
live 2026-12-02); no separate light-theme work needed.
Details + settled names →
`docs/FEATURES/FAST_READ.md`.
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

⸻

6. Main Application UX Architecture

The main application uses a modern, minimal Android UI.

Current navigation (bottom tabs, `SeeLessAppRoot`):

Home · Read · Speak · Voices · Settings
(+ Plan route from Home / navigation)

The UI supports:

* English
* Vietnamese

Localization belongs to the application UI layer.

Core domain logic must not depend on the displayed UI language.

The bottom navigation structure is the current preferred direction and may evolve during implementation if usability testing reveals a better structure.

⸻

7. Text Model Architecture

The application distinguishes between captured text and persistent text history.

There is no core History/Saved Text subsystem.

The important runtime concept is:

CapturedText
      ↓
ActiveText
      ↓
Current Action / Session

ActiveText exists to allow the current text to be reused by contextual actions.

For example:

ActiveText
   ├── Speak
   ├── Translate + Speak
   ├── Summarize + Speak
   ├── OCR + Speak
   └── Explain + Speak

Active Text is not a permanent text library.

The application should not introduce persistence merely to support these contextual actions.

⸻

8. Capture Architecture

8.1 Capture Priority

Clipboard is one capture source (primary daily path). Capture is source-agnostic via the Capture Event Engine.

Target experience:

User copies text
      ↓
Clipboard text becomes available
      ↓
Controlled capture detection
      ↓
ActiveText
      ↓
Smart Bubble

Other capture mechanisms remain secondary:

Process Text
Share
OCR
Future capture sources

⸻

8.2 Clipboard Restrictions

Android restricts background clipboard access, especially for applications that are not the foreground application.

Therefore:

* Continuous uncontrolled clipboard polling is forbidden.
* Clipboard access must use an Android-compatible controlled strategy.
* Capture behavior must respect Android lifecycle and platform restrictions.
* User-triggered interactions should be preferred where required by the platform.

The exact implementation strategy belongs in this document’s detailed implementation sections and/or dedicated ADRs.

The architecture must not assume unrestricted background clipboard access.

⸻

9. Text Processing Architecture

Text processing sits between capture and action execution.

Conceptually:

CapturedText
     ↓
TextPreprocessor
     ↓
Language Detection
     ↓
Text Segmentation
     ↓
Action-specific processing

TextPreprocessor may handle:

* Whitespace normalization
* Unnecessary formatting cleanup
* Text normalization
* Basic text validation
* Preparation for segmentation
* Preparation for speech

Language detection is a separate conceptual responsibility even if implementations are combined.

Full mixed-language segmentation is research/future, not implemented:
`:reader` has no language segmentation (one language tag per document).

⸻

10. Bilingual Speech Architecture

The application supports English and Vietnamese text.

The speech pipeline must account for text that contains both languages.

Conceptually:

Input Text
    ↓
Language Detection
    ↓
┌──────────────────────────────┐
│ Single language              │
│ → matching speech capability │
│                              │
│ Short mixed-language text    │
│ → direct bilingual reading   │
│   when provider supports it  │
│                              │
│ Long mixed-language text     │
│ → language segmentation      │
│ → appropriate voice/engine   │
│ → continuous playback       │
└──────────────────────────────┘

Short bilingual text

For short text containing English and Vietnamese, the application may allow direct reading when the selected engine can produce acceptable results.

The system should avoid unnecessary segmentation when it provides no meaningful benefit.

Long bilingual text

For longer mixed-language content:

Long Text
    ↓
Language Segmentation
    ↓
English Segment → English-capable SpeechProvider
Vietnamese Segment → Vietnamese-capable SpeechProvider
    ↓
Ordered Playback
    ↓
PlaybackController

The resulting segments should be presented to the user as one coherent playback session.

Language detection determines language characteristics.

It does not directly select a specific provider implementation.

Provider capability determines which speech engine/voice is appropriate.

Full language segmentation of long mixed text is design/future, not
implemented — current speech reads through the selected provider directly.

⸻

11. Action Orchestration Architecture

The application should distinguish between the captured text and the action performed on that text.

Conceptually:

ActiveText
    ↓
ActionOrchestrator
    │
    ├── Speak
    ├── Translate + Speak
    ├── Summarize + Speak
    ├── OCR + Speak
    ├── Explain + Speak
    └── Future Actions

The Action Orchestrator coordinates actions but should not contain provider-specific implementation.

⸻


## Capture Event Engine (canonical)

Capture Sources are **not** limited to Clipboard:

```
ClipboardChanged | Manual Clipboard Capture | ShareText | ProcessText | future

### Clipboard access evidence (Xiaomi, v0.8.0)

Event-driven path (`focusedGesture=false`) has been observed to succeed (`CLIP_READ_SUCCESS`) while overlay-triggered manual reads (`focusedGesture=true`) often fail (`CLIP_READ_BLOCKED` / empty) when another app is focused.

Architectural direction under investigation: use event-driven updates as a **latest clipboard snapshot** substrate for M1 Capture Clipboard Now, without promoting ClipboardChanged to an AutoSpeak speech trigger.

Do not claim this path is universal across Android/OEM versions. Do not mandate FGS/Accessibility/polling in architecture until a separate investigation locks the smallest correct implementation.


        ↓
Capture Event Engine
        ↓
ActiveText Manager / ActiveTextHolder
        ↓
Speech / PlaybackController  +  Smart Bubble (core interaction)
```

- Clipboard is **one** Capture Source.
- M1: AutoSpeak OFF. Speech triggers = Smart Bubble tap (manual clipboard capture), ShareText, ProcessText.
  ClipboardChanged may only refresh a latest-clipboard snapshot/cache (under investigation); must not auto-Speak.
- M2: ClipboardChanged → ActiveText → Speak (AutoSpeak ON). Same Capture Event Engine pipeline.
- Do not big-bang rewrite; evolve incrementally.
- Smart Bubble is a **core product feature**, not only an overlay presentation module.
- Bubble **presentation** states: Hidden, Appearing, Floating, Expanded, Docked.
- **Playback** states: Idle, Preparing, Playing, Paused, Stopped, Completed, Error.
- **Invariant:** Playing or Paused → Bubble presentation MUST be Docked.

See AI_CONTEXT Canonical Architecture Summary and docs/FEATURES/SMART_BUBBLE.md.

## 12. Smart Bubble Architecture
Smart Bubble is an app-owned floating overlay.

It is implemented by SeeLess using standard Android overlay APIs and does not depend on Xiaomi, OPPO, Samsung, or other OEM-specific UI APIs.

Smart Bubble is not:

• an Android system bubble implementation
• an OEM Quick Ball implementation
• a Dynamic Island replacement

The same Smart Bubble component supports both:

• normal floating presentation
• minimal edge-docked presentation
Edge docking is a behavior/state of Smart Bubble, not a separate feature or module.

Docking implementation constraints (0.9.11 DockRestore, Xiaomi PASS):

• Edge coordinates must use full-display metrics suitable for TYPE_APPLICATION_OVERLAY
  (`maximumWindowMetrics` / `getRealMetrics`). Avoid `currentWindowMetrics` alone on OEM devices
  where it can undersize the overlay space and mis-place the right edge.
• Do not reintroduce FLAG_LAYOUT_NO_LIMITS solely for EdgeIdle half-retract; the flash
  status/navigation-bar fix must remain. EdgeIdle peek uses reduced visual width at the edge.
• When edge-docked / visually retracted, keep a larger invisible touch target than the visual
  width so interaction stays as easy as floating. Never equate visual width with hit area.

Smart Bubble Visibility Model

Smart Bubble is contextual, not permanently visible — but under the M1
simplified rule it stays available as a capture entry while the feature
is ON: EdgeIdle (half-peek) when ready, docked (Active) while Playing /
Paused. There is no auto-hide: the Bubble stays until the user hides it.

Smart Bubble should not be used as an indicator that the application itself is enabled or running.

This allows Smart Bubble to remain lightweight and avoid permanently occupying screen space.

Smart Bubble Responsibilities

Smart Bubble is responsible for:

• Floating presentation
• Edge-docked presentation
• Position and snap behavior
• Lightweight touch interaction
• Dragging
• Features Menu presentation
• Bubble-specific UI state
• Replay interaction while the current ActiveText remains available
• Auto-tuck after 3s idle (tuck to half-peek, not hide); no auto-hide

Smart Bubble does not own:

• Speech synthesis
• Playback orchestration
• AI processing
• Translation processing
• Speech provider selection
• Audio session ownership

These responsibilities belong to the appropriate application modules.

Architecture Rule – Smart Bubble Visibility

Feature ON ≠ Bubble Always Visible.

Smart Bubble / Sidebar appears when there is a relevant text/speech context (or as required by product visibility rules).  
After speech ends, Idle/Ready may keep the docked control available.

**Idle / Ready 8-minute auto-hide:** deleted (`IdleReadyTimeout` removed,
not just disabled) — do not treat auto-hide as active runtime behavior.
Re-enabling is a product decision; do not assume it is on when reading
older paragraphs.
⸻

12.1 Bubble Interaction

**SOURCE TRUTH (0.9.12 + Fast Read):** Primary single tap is **not** Pause/Resume/Replay.

Primary interaction (follows the bubble mode):

Single Tap
    ↓
Speak mode: Capture Clipboard Now
    ↓
LatestClipboardSnapshot.consume() if available
    else focused clipboard read (ClipboardCaptureActivity when required)
    ↓
ActiveText = newest usable text
    ↓
Speak from the beginning (restart session if needed)

Fast Read mode: focused capture → open Read Lite (no Speak, no main app)

Long press:

Long Press
    ↓
Expand Features Menu

### Expand Features Menu — structure LOCKED (0.9.11-minor-fix-ver2)

Stable menu slots (order and names fixed; do not reorder/rename/remove from architecture):

Expand Features Menu
    │
    ├── 🫧 Use Bubble For: Speak / Fast Read (mode toggle, first row)
    ├── 🔊 Speak From Clipboard / 📖 Read From Clipboard (Capture row)
    ├── ⏹️ STOP
    ├── 🔁 Replay
    ├── 🌐 Translate + Speak
    ├── ✨ Summarize + Speak
    ├── 🚫 Hide sidebar
    └── 🫧 Open AI Speech

Incomplete capabilities (Translate / Summarize, future OCR, etc.) may be **hidden by feature flag**
(`SHOW_INCOMPLETE_AI_MENU` or equivalent). They must **not** be deleted from the architecture slot list
so re-enable keeps UX consistency.

Planned slot (deferred, not in the locked order yet): **OCR Screen Translate** — tap it in the
Smart Sidebar / expand menu → the menu hides → the app captures the current screen itself, OCRs it,
translates it, and overlays the translated text **in place, replacing the original text on screen at
its own position**, exactly like Google Lens screen translate (Manh 2026-12-04). Full spec →
`docs/TASK_QUEUE.md` (`FEAT-OCR-SCREEN`).

Drag:
  → Move Bubble
Edge proximity:
  → Optional snap to left/right edge


Collapsed / Edge-Docked State

**Primary tap follows the bubble mode** (same command as the menu Capture
row's opposite), regardless of Playing / Paused / IdleReady:

Tap while Playing
  → Speak mode: capture latest clipboard → replace ActiveText → **restart Speak** from start
  → Fast Read mode: focused capture → open Read Lite
  (Pause is **not** the primary tap; use Expand Menu → STOP or system media controls)

Tap while Paused
  → Speak mode: capture latest clipboard → replace ActiveText → Speak from start
  → Fast Read mode: focused capture → open Read Lite
  (Resume is via media controls / explicit UI — **not** primary Bubble tap)

Tap while Idle / Ready
  → Speak mode: capture latest clipboard → Speak (if snapshot/clip available)
  → Fast Read mode: focused capture → open Read Lite
  → Does **not** mean “Replay old ActiveText only” unless capture returns the same text

Long press
  → Expand Features Menu (Capture / STOP / Replay / …)

Drag
  → Reposition; on release → **snapToEdge** (DockRestore)

Hit targets while docked use **HIT_PADDING_DP = 28** (virtual touch padding beyond narrow visual tab).

The exact gesture thresholds and animation behavior are UX implementation details and should remain separate from speech/playback logic.

### Two positions (concept — future, not implemented)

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

⸻

13. Smart Bubble Lifecycle

**Presentation vs playback (locked):**
- Bubble/Sidebar UI state ≠ SpeechSession / PlaybackController state
- **Invariant:** Playing or Paused → presentation **MUST be Docked**
- Hiding the overlay does **not** stop playback

**Runtime overlay owner:** `SmartSidebarOverlayManager` (edge tab / Quick-Ball-like; not circular chat-head).

Core lifecycle (presentation-oriented; taps mapped to **current** product semantics):

Hidden
   ↓
Appearing / EdgeIdle
   ↓
User primary tap → capture in the current bubble mode (not “only Resume”)
   ↓
Docked while Playing
   ↕
Paused (still Docked)
   ↓
Speech ends
   ↓
Idle / Ready (docked; entry still usable)
   │
   ├── Primary tap → capture in the current bubble mode again (may replace ActiveText)
   ├── Menu Replay → Replay current ActiveText (if still held)
   └── No auto-hide — the Bubble stays until the user hides it

Expanded interaction:

EdgeIdle / Docked
   ↓
Long Press
   ↓
ExpandedMenu
   ↓
Action Selected (Capture / STOP / Replay / Translate / Summarize / Hide / Open app)
   ↓
Action Processing (AI optional; Translate/Summarize may be feature-flag incomplete)
   ↓
Speech if action requires speak
   ↓
Docked while Playing / Paused
   ↓
Idle / Ready
   │
   ├── Primary tap → capture in the current bubble mode
   ├── Menu Replay → Replay ActiveText if available
   └── No auto-hide — the Bubble stays until the user hides it

Bubble Lifecycle Behavior

Hidden  
The Bubble is not displayed.  
The application may remain enabled and ready to receive a new supported text capture event.  
Hidden does not mean Smart Bubble is disabled.

Appearing  
The Bubble is being presented after a new relevant text/session event.

Visible / Floating  
The Bubble is displayed as a normal floating contextual overlay.  
User may:  
• Tap → capture in the current bubble mode (Speak: Start Speak; Fast Read: open Read Lite)  
• Long press → Expand Features Menu  
• Drag → Move Bubble  
• Move near screen edge → Optionally snap to left or right edge

Speaking  
When speech starts, the Bubble does **not** disappear.  
Instead, it transitions into a minimal edge-docked presentation.  
This keeps the speech interaction available without leaving a large floating control on screen.

Docked (presentation) while Playing (playback)  
The Sidebar remains visible as a small edge-docked controller while speech is playing.  
User may:  
• **Primary tap → capture in the current bubble mode** (Speak: Capture Clipboard Now + Speak; Fast Read: open Read Lite; may replace session)  
• Long press → Expand Features Menu (includes **STOP**, **Replay**)  
• Drag → Reposition / **snapToEdge** on release  

Playback continues independently through PlaybackController + MediaSession.

Paused  
The Sidebar remains docked.  
Pause/Resume primarily via **system media controls** / explicit menu actions — **not** primary Bubble tap.

Idle / Ready  
When speech finishes, the docked control may remain.  
ActiveText may remain available for **Replay** via Expand Menu.

**Idle Timeout Rule:**

- Deleted 2026-12-01: the 8-minute auto-hide (`IdleReadyTimeout`) was
  removed from the code, not just disabled. There is no auto-hide; the
  Bubble stays until the user hides it. Re-enabling is a product decision.

Replay Behavior

Replay is supported while ActiveText remains available, typically via **Expand Features Menu → Replay** (or equivalent explicit control).

Primary Bubble **tap** is capture in the current bubble mode (Speak:
Capture+Speak; Fast Read: open Read Lite), not “Replay only”.

If ActiveText was released and no snapshot/clip is available, user must capture again (copy + tap, Share, ProcessText, or in-app Speak).
-----
13.1 ActiveText and Smart Bubble Session

ActiveText represents the temporary text associated with the current interaction/session.

It is not:

* History
* Saved Text
* a persistent text library
* a database record

Session Creation

A new supported text capture event creates or replaces the current ActiveText.

Examples:
Clipboard changes
       ↓
New ActiveText
       ↓
New Smart Bubble session

Share / Process Text
       ↓
New ActiveText
       ↓
New Smart Bubble session

If the clipboard content has not changed, the existing ActiveText may remain available for Replay during the temporary Idle / Ready window.

Clipboard Change

A changed clipboard value is treated as a new text session.

The previous session should no longer be treated as the current primary context.

ActiveText A
     ↓
Clipboard changes
     ↓
ActiveText B
     ↓
New interaction session

This allows Smart Bubble behavior to remain contextual without introducing persistent text history.

ActiveText Lifetime

ActiveText should remain available only for as long as required by the current interaction and Replay window.

Typical lifecycle:
Captured Text
     ↓
ActiveText
     ↓
Speaking
     ↓
Idle / Ready
     ↓
Replay allowed
     ↓
ActiveText stays until replaced by a new capture (no timed release)

No persistent storage is required for this behavior.
⸻

14. Playback Architecture

PlaybackController is independent from the Smart Bubble UI.

It owns the lifecycle of an active playback session.

Conceptually:

SpeechProvider
      ↓
PlaybackController
      ↓
Playback Session
      ↓
Audio Output

Possible states:

Idle
Preparing
Playing
Paused
Completed
Error
Stopped

The exact state model will be formalized in:

docs/CONTRACTS/PlaybackController.md

⸻

14.1 Playback Responsibilities

PlaybackController may manage:

* Current playback session
* Ordered speech segments
* Play
* Pause
* Resume
* Stop
* Completion
* Error handling
* Provider output coordination
* MediaSession state
* Transition between language segments

It must not render UI.

⸻

14.2 Playback Independence

The Bubble lifecycle and playback lifecycle are separate.

Bubble:
Visible / Floating
   ↓
Tap (capture in the current bubble mode)
   ↓
Edge-dock (Docked)
   ↓
Playing / Paused
   ↓
Speech ends → Idle / Ready
   ↓
No auto-hide — stays until the user hides it

Playback:
Preparing
   ↓
Playing
   ↓
Continues independently through PlaybackController and MediaSession

Closing or hiding the Smart Bubble must not terminate an active playback session.

⸻

15. Speech Provider Architecture

The fundamental speech contract is:

Speech Request
      ↓
SpeechProvider
      ↓
Speech Output

A provider is responsible for speech synthesis.

A provider does not own:

* Smart Bubble UI
* Application navigation
* AI actions
* Playback queue
* Global fallback policy
* Persistent text history

Possible provider errors include:

ENGINE_UNAVAILABLE
VOICE_NOT_FOUND
NETWORK_ERROR
TIMEOUT
SYNTHESIS_ERROR
UNSUPPORTED_LANGUAGE

The exact error model belongs in the SpeechProvider contract.

15.1 Settled design — Engines, two drivers, word-sync (Manh 2026-12-04)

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

⸻

16. Provider Capability Model

Providers may differ in:

* Supported languages
* Voice availability
* Offline/online capability
* Streaming capability
* Maximum text size
* Playback behavior
* Quality
* Initialization requirements

The architecture should therefore represent provider capabilities explicitly rather than assuming every provider behaves identically.

For bilingual speech:

Language Detection
       ↓
Required Language
       ↓
Provider Capability
       ↓
Suitable Voice / Engine

⸻

17. Provider Resolver & Fallback

Provider resolution should not be unnecessarily complex during MVP development.

Implemented: Auto mode ranks usable engines (Google preferred when
available); manual mode persists the selected package; fallback when the
preferred engine fails init. The resolver selects a suitable provider
based on:

* User preference
* Language
* Voice
* Provider availability
* Offline/online capability
* Provider capability
* Failure state

Conceptually:

Speech Request
      ↓
ProviderResolver
      ↓
Suitable SpeechProvider
      ↓
PlaybackController

Fallback should be transparent where possible.

The user should not need to manually recover from a provider failure when another compatible provider can successfully continue the session.

⸻

18. AI Provider Architecture

AI providers are separate from speech providers.

The AI layer transforms text.

AI Request
    ↓
AI Provider
    ↓
Text Result

Possible AI actions:

Summarize
Translate
Explain
Rewrite
Future actions

AI providers may expose:

* Provider
* Model
* API configuration
* API errors
* Request/response handling

The AI layer must not become the playback layer.

⸻

19. Expand Features Menu

The Features Menu operates on the current ActiveText.

Potential actions:

- Speak
- Translate + Speak
- Summarize + Speak
- OCR + Speak
- Future Actions

Translate + Speak:
- Incomplete slot — placeholder, no backend (not functional yet).
- When implemented, the resulting translated text is passed to the existing SpeechProvider and PlaybackController pipeline.

OCR + Speak:
- Future feature.
- Not part of the core MVP.

Summarize + Speak:
- Incomplete slot — requires an AI Provider/API.
- AI produces summary text only.
- Summary text is passed to the existing SpeechProvider and PlaybackController pipeline.

The intended architecture is:

ActiveText
    ↓
Summarize + Speak
    ↓
AI Provider
    ↓
Summary Text
    ↓
Language Detection
    ↓
SpeechProvider
    ↓
PlaybackController
    ↓
Audio Output

The AI API performs the summary.

The existing speech engine performs the speech synthesis.

AI-generated voice/audio is not required for this feature.
⸻

20. AI / API Configuration

AI configuration is optional.

Basic speech functionality must work without an AI API.

Settings conceptually provide:

Settings
  └── AI / API
        ├── Provider
        ├── API Key
        └── Model

The UX should minimize manual configuration.

Where safe and appropriate:

* provider defaults may be automatic
* model selection may be automatic
* user may override provider/model
* API key is entered only when required

API credentials must not be hardcoded into the application.

Detailed credential storage/security behavior belongs in the security architecture and relevant ADRs.

⸻

21. System Media Architecture

Speech playback should integrate with Android’s media infrastructure.

Conceptually:

PlaybackController
      ↓
Foreground Playback Service
      ↓
MediaSession
      ↓
MediaStyle Notification
      ↓
Android System Media Controls
      ↓
OEM System UI

This allows supported devices to provide:

* Lock-screen controls
* Notification controls
* System media controls
* OEM media surfaces
* Dynamic notification experiences
* Dynamic Island-style experiences where supported

The application should use standard Android APIs as the architectural baseline.

----
Smart Bubble is the OEM-independent fallback interaction surface for speech playback.

Android MediaSession and standard system media controls are preferred system-level playback surfaces.

OEM-specific Dynamic Island-style or Live Capsule UI may provide an additional presentation layer where supported.

SpeechProvider
      ↓
PlaybackController
      ↓
Foreground Playback Service
      ↓
MediaSession
      ↓
MediaStyle Notification
      ↓
Android / OEM System UI

Smart Bubble remains independent of OEM-specific media UI.

Core speech functionality must not depend on Dynamic Island, Live Capsule, Xiaomi, Samsung, OPPO, or other OEM-specific presentation APIs.

If an OEM-specific system media surface is unavailable, Smart Bubble continues to provide the application’s own playback interaction.

# Architecture Rule

Smart Bubble visibility is contextual.

The Bubble should not remain permanently visible merely to indicate that Smart Bubble is enabled.
Instead:
Feature ON
    ≠
Bubble Always Visible
The Bubble appears when there is a relevant text/speech context, remains available for Replay after speech ends, and stays until the user hides it (no auto-hide — the 8-minute timeout was deleted).

This preserves:

* minimal screen intrusion
* immediate contextual feedback
* Replay convenience
* OEM-independent interaction
* simple implementation
* separation between feature state and UI visibility
⸻

22. Dynamic Island / OEM Architecture

Smart Bubble is the OEM-independent fallback interaction surface.

Android MediaSession and standard system media controls are preferred system-level playback surfaces.

OEM-specific Dynamic Island-style UI is optional and must not be required for core functionality.

                 SeeLess
                    │
          ┌─────────┴─────────┐
          │                   │
    Smart Bubble          Playback
   app-owned overlay     Controller
          │                   │
   ┌──────┴──────┐            ↓
 Floating       Docked    MediaSession
          │                   ↓
    Expand Menu          Android/OEM UI

The application must not depend on a proprietary OEM Dynamic Island API for core playback.

Target architecture:

PlaybackController
      ↓
MediaSession
      ↓
Standard Android Media APIs
      ↓
System / OEM Presentation

Supported devices may independently present playback through:

* Android system media controls
* Xiaomi / HyperOS
* Samsung
* OPPO
* other OEM interfaces

The application should not assume that every device exposes the same visual presentation.

OEM-specific implementations should only be added when there is a clear technical requirement and should be isolated from the core playback architecture.

⸻

23. Foreground Playback Service

A foreground service may be required to maintain reliable playback while the application is not visible.

The service is responsible for the runtime playback environment.

Conceptually:

Playback starts
      ↓
Foreground Playback Service
      ↓
MediaSession
      ↓
PlaybackController

The service must not become a container for unrelated business logic.

Its responsibility is primarily maintaining the playback lifecycle required by Android.

The exact service lifecycle, Android version behavior, and restrictions must be documented during implementation and/or ADRs.

⸻

24. Accessibility Shortcut Architecture

A narrow Accessibility Service exists as a stub
(`SeeLessAccessibilityService`): `eventTypes = 0` (no screen
monitoring), empty event handler, no UI trigger wired to it — it is not
a working entry point. Reading the clipboard via Accessibility is
forbidden by this architecture.

Target behavior if wired later (product decision):

Accessibility Shortcut
       ↓
Focused clipboard capture (existing pipeline, not Accessibility events)
       ↓
Create ActiveText
       ↓
Speak
       ↓
PlaybackController
       ↓
System Media

The feature is intentionally limited.

It is not intended to provide:

* Full screen-reader functionality
* Screen monitoring
* OCR automation
* General accessibility automation
* General-purpose accessibility assistant

The shortcut should reuse the existing speech and playback architecture rather than creating a separate speech pipeline.

⸻

25. Settings Architecture

Settings should primarily configure behavior rather than duplicate application logic.

High-level areas may include:

Settings
   │
   ├── Language
   │
   ├── Voice
   │
   ├── Bubble (Use Bubble For: Speak / Fast Read)
   │
   ├── Speech
   │
   ├── AI / API
   │
   └── System / Permissions

The exact final Settings UI may evolve.

Settings should not expose unnecessary technical complexity to the user.

User-facing configuration should be minimal where automatic selection is possible.

⸻

26. Application Lifecycle

The application has several independent lifecycles.

App UI Lifecycle
       │
       ├── Main App
       │
       └── Settings / Voice
       
Contextual Lifecycle
       │
       ├── Capture
       ├── ActiveText
       └── Smart Bubble
Playback Lifecycle
       │
       ├── PlaybackController
       ├── Foreground Service
       └── MediaSession

These lifecycles must not be unnecessarily coupled.

In particular:

Closing or hiding the Smart Bubble must not terminate an active playback session.

⸻

27. Permission Strategy

Permissions should be requested only when required by the corresponding feature.

Potential permissions/capabilities include:

Overlay

SYSTEM_ALERT_WINDOW

Required for the Smart Bubble overlay architecture.

Notifications

Android 13+ notification permission may be required for user-visible notifications.

Accessibility

Accessibility capability is required only if the Accessibility Shortcut feature is implemented using an Accessibility Service.

Permissions must not be requested simply because they may be useful in future features.

⸻

28. Error Handling Architecture

The architecture favors lightweight, non-blocking error handling.

Core principle:

Do not interrupt the user unnecessarily.

For example:

Speech Provider fails
       ↓
Try valid fallback if available
       ↓
Success
       ↓
Continue silently

If no valid recovery exists:

Speech Provider fails
       ↓
No fallback
       ↓
Short user feedback
       ↓
Session ends safely

Avoid unnecessary modal dialogs for transient speech failures.

Errors should be represented at the domain/provider boundaries and translated into appropriate UX by the UI layer.

⸻

29. Security & Privacy

The application should minimize stored user content.

Core principle:

Text is processed for the current task, not retained as a permanent library.

Important rules:

* No unnecessary text persistence
* No History/Saved Text subsystem in the core product
* API keys must not be hardcoded
* Credentials must be stored using an appropriate secure mechanism
* AI requests should be made only when the user invokes an AI action
* Cloud processing should be explicit and feature-driven
* Core speech should work without AI/cloud processing where supported

The exact credential-storage mechanism and privacy implementation should be documented before production release.

⸻

30. Testing Architecture

Testing should follow architectural boundaries.

Phase 0–1

Minimum:

* Project builds successfully
* Basic domain unit tests
* Smart Bubble manual testing
* Clipboard capture testing
* Android TTS testing
* Playback lifecycle testing
* Real-device testing

Provider tests

Use fake providers to test:

PlaybackController
        ↓
FakeSpeechProvider

This allows testing playback logic without requiring a real TTS engine.

Later

Add:

* Provider contract tests
* Language detection tests
* Bilingual segmentation tests
* AI action tests
* MediaSession tests
* Accessibility entry-point tests
* OEM/device testing

100% test coverage is not a project requirement.

Behavioral correctness is more important than an arbitrary coverage percentage.

⸻

31. State Management

State should be owned by the layer responsible for it.

Examples:

Smart Bubble State
    → Overlay / Bubble state machine
Playback State
    → PlaybackController
Active Text
    → Current application/session context
Provider State
    → Provider implementation
AI Request State
    → AI action layer

No single global state object should become responsible for the entire application.

The detailed Smart Bubble state machine will be formalized separately.

⸻

32. Architecture Boundaries

The following boundaries are mandatory.

Smart Bubble

UI only

It must not directly synthesize speech.

Capture

Capture only

It must not select providers or control playback.

AI

Text intelligence only

It must return text to the speech pipeline rather than owning audio playback.

SpeechProvider

Speech synthesis only

It must not own application-wide queueing or UI.

PlaybackController

Playback orchestration

It must not render UI.

MediaSession / Service

System playback integration

It must not become the application business-logic container.

⸻

33. Future Extension Points

The architecture intentionally leaves room for:

Smart Bubble
   ├── Speak
   ├── Translate + Speak
   ├── Summarize + Speak
   ├── OCR + Speak
   ├── Explain + Speak
   └── Future contextual actions

Other future extensions may include:

* Additional TTS providers
* Offline speech engines
* Advanced language detection
* More languages
* Voice customization
* Additional system entry points
* Additional OEM integrations where justified
* OCR Screen Translate — Lens-style in-place overlay (deferred; spec in `docs/TASK_QUEUE.md`, `FEAT-OCR-SCREEN`)

Future features must reuse the existing capture → processing → action → speech → playback architecture whenever possible.

### Inline Speak

Inline Speak is a future contextual reading surface designed to allow the user to start speech directly from a text block without requiring the Clipboard → Smart Bubble flow.

Conceptually:

Text Block
    ↓
Inline Speak control
    ↓
ActiveText / Current Context
    ↓
Action Orchestration
    ↓
PlaybackController
    ↓
SpeechProvider

Inline Speak should reuse the existing speech and playback architecture.

It must not introduce a second speech or playback pipeline.

The exact mechanism for detecting text blocks and presenting the inline control is intentionally not fixed in this architecture version and should be evaluated separately for Android platform capabilities, accessibility requirements, compatibility, and policy constraints.

⸻

34. Architecture Constraints

AI agents MUST NOT:

* Put speech synthesis logic inside Smart Bubble
* Put AI logic inside Smart Bubble
* Put UI logic inside SpeechProvider
* Put queue/session orchestration inside SpeechProvider
* Put persistent text history into the core speech flow
* Make AI mandatory for basic speech
* Make AI APIs responsible for speech audio when existing TTS can synthesize the text
* Introduce permanent floating UI
* Assume unrestricted background clipboard access
* Make core playback depend on an OEM Dynamic Island implementation
* Introduce unnecessary dependencies without approval
* Create a second independent playback pipeline for Accessibility Shortcut
* bypass established architecture boundaries for convenience

Any significant architecture change requires:

1. Update ARCHITECTURE.md
2. Create/update an ADR when appropriate
3. Update PROJECT_STATE.md
4. Update relevant contracts
5. Update TASK_QUEUE.md if implementation work is affected

⸻

35. Implementation Phasing

The architecture supports incremental implementation.

Phase 0 — Foundation

* Repository
* Documentation
* Architecture
* Contracts
* Basic project skeleton

Phase 1 — Core Speech

Clipboard
   ↓
ActiveText
   ↓
Smart Bubble
   ↓
Android TTS
   ↓
PlaybackController

Focus:

* Capture
* Bubble
* Basic speech
* Playback lifecycle
* Basic system integration

Phase 2 — Speech Provider Expansion

* Provider abstraction
* Additional providers
* Provider capabilities
* Resolver
* Fallback

Phase 3 — Bubble / System Playback Evolution

* Expand Features Menu
* Contextual actions
* MediaSession refinement
* Foreground playback
* OEM/system media testing

Phase 4 — AI Actions

* AI provider abstraction
* API configuration
* Translate + Speak
* Summarize + Speak
* Explain + Speak
* Other AI actions

Phase 5 — Accessibility

* Accessibility Shortcut
* Reuse existing capture/speech/playback architecture

Phase 6 - Future Phase — Inline Reading

* Inline Speak
* Contextual animated Speak control
* Text-block interaction
* Reuse existing speech/playback pipeline

Phase 7 — Polish / Device Ecosystem

* UX refinement
* Language refinement
* Bilingual quality
* OEM behavior
* Performance
* Reliability
* Production hardening

Exact phase boundaries may evolve through docs/MASTER_PLAN.md.


⸻

36. Current Architecture Status

Status: LOCKED

This document replaces the assumptions of the previous architecture draft where they conflict with the current product direction.

Current authoritative architectural decisions include:

* Clipboard is one capture source (primary daily path); Capture Event Engine is shared
* Active Text replaces History/Saved Text as the runtime text concept
* Smart Bubble is contextual and temporary
* Smart Bubble edge-docks (collapses) when speech starts
* After speech ends, Bubble enters Idle / Ready state (Replay available)
* No auto-hide: the Bubble stays until the user hides it; ActiveText stays until replaced
* Playback continues independently of Bubble visibility
* Playback is controlled by PlaybackController
* Speech is provider-based
* AI and SpeechProvider are separate
* AI APIs return text, not required speech audio
* Existing speech engines synthesize AI-generated text
* English + Vietnamese UI is supported
* English/Vietnamese bilingual speech is supported conceptually
* Long bilingual text may be segmented by language
* Short bilingual text may use direct bilingual reading when appropriate
* Expand Features Menu is the future contextual-action surface
* Translate + Speak / Summarize + Speak / OCR + Speak are extension points
* AI/API configuration is optional
* Standard Android media infrastructure is the baseline for system playback
* OEM Dynamic Island-style UI is optional and device-dependent
* Accessibility Shortcut reuses the existing speech pipeline
* No permanent floating button
* No persistent History/Saved Text system

⸻

37. Related Documents

Product context:

AI_CONTEXT.md

Roadmap:

docs/MASTER_PLAN.md

Implementation state:

docs/PROJECT_STATE.md

Task queue:

docs/TASK_QUEUE.md

Technical contracts:

docs/CONTRACTS/

Architecture decisions:

docs/ADR/

Agent rules:

AGENTS.md

Build/setup:

BUILD_FROM_ZERO.md

⸻

## Clipboard capture (M1+)
Authoritative path: explicit user action or AutoSpeak trigger → ClipboardCaptureActivity (focus) → getPrimaryClip → ActiveText → Speak.
Background OnPrimaryClipChanged is not the authoritative content source.

## Provider Boundary Contract

SeeLess = orchestration layer (engine selection + playback + capture + Bubble).
TTS provider apps own voices, language packs, and voice IDs.
Settings must not embed a SeeLess-owned voice catalog.

## AutoSpeak and clipboard events (locked 2026-09-11)

SeeLess is not a clipboard daemon.

**AutoSpeak provides best-effort automatic trigger when Android exposes clipboard change events. It does not guarantee cross-app clipboard interception.**

This is an Android platform/OEM limitation, not a SeeLess architecture bug.

Authoritative clipboard speak path remains focused `ClipboardCaptureActivity` (explicit user action or AutoSpeak candidate when an event is delivered).

Share / ProcessText uses headless `TextCaptureEntryActivity` → ActiveText → Speak → finish (PASS).

Do not introduce polling, Accessibility-as-AutoSpeak, or OEM clipboard hacks.

## Long-form TTS (0.9.5)

`AndroidTtsSpeechProvider` splits text with `TtsTextChunker` under
`TextToSpeech.getMaxSpeechInputLength()` and queues utterances
(QUEUE_FLUSH + QUEUE_ADD). ActiveText and Capture keep the **full** string.
UI may show a preview; speech is not truncated.

## M1/M2 ownership principle (locked 2026-09-15)

```
SeeLess does not own clipboard interception.

SeeLess owns:
  - explicit capture flow
  - focused clipboard access
  - speech pipeline

Background clipboard observation is optional / best-effort only.
```

Agents must not reopen clipboard-daemon, polling, Accessibility-as-AutoSpeak, or OEM permission hacks as default architecture.

### Smart Bubble visibility (M1)

No auto-hide: the 8-minute Idle/Ready auto-hide was deleted
(`IdleReadyTimeout` removed 2026-12-01, not just disabled). The Bubble
stays available as a user-triggered capture entry until the user hides
it. Re-enabling an auto-hide is a product decision.

## App shell (0.9.8-dev)

UI uses HorizontalPager + floating header/nav. Does not change domain capture or speech boundaries.
TTS provider selection lives in Voices tab; Settings holds app preferences and informational sections.
Tabs: Home · Read · Speak · Voices · Settings (Read tab added with Fast Read, 2026-12-01).

## CloudTtsProvider (future — 0.9.9-dev preparation)

```
CloudTtsProvider
    → Google Cloud TTS API (optional)
    → API key in secure storage (prefs for now; migrate to EncryptedSharedPreferences)
    → on failure / offline → Android system TTS fallback
```

- Free plan remains local TTS.
- Cloud is optional; never required for core clipboard reading.
- Do not implement billing or live Cloud speak in 0.9.9-dev.

## Documentation pointers (0.9.10-dev)

- Play distribution: `docs/PLAY_STORE_READINESS.md`
- Future cloud voices: `docs/CLOUD_TTS_ARCHITECTURE.md`
- Mixed-language Auto-detect: `docs/RESEARCH/AUTO_DETECT_LANGUAGE.md`

App shell UI (pager/nav) does not change domain capture or speech boundaries.

## Bubble / Sidebar shared appearance (0.9.11-dev)

```
AppFeaturePreferences
  bubbleSidebarPreset / opacity / autoRotate / intervalMs
        ↓
BubbleSidebarAppearanceResolver (overlay module)
        ↓
SmartSidebarOverlayManager (and future Smart Bubble)
```

User auto-rotation ≠ any former DEV A/B trial timer.
Gesture Sidebar ↔ Bubble is **not** implemented yet (0.9.12 research).

## Entitlement (0.9.11-dev foundation)

```
DevTestEntitlementSource (prefs, DEBUG UI only)
        ↓
EntitlementResolver
        ↓
Feature gates (future)

Later:
Play Billing → RealEntitlementSource → EntitlementResolver
```

DEV visual trial ≠ user auto-color ≠ 7-day trial ≠ paid entitlement.

⸻

## SOURCE TRUTH APPENDIX (0.9.12 — do not ignore)

This appendix overrides any older contradictory prose above.

### Version
- versionName: `0.9.12-FreePlan-Stable-Release-OK`
- versionCode: `40`
- Product baseline for release **preparation** — not Google Play published by itself

### Capture (M1 locked)
- **Authoritative outside-app path:** user explicit capture via Smart Bubble tap → **ClipboardCaptureActivity** (transient focus) → `getPrimaryClip()` → ActiveText → Speak
- `LatestClipboardSnapshot`: best-effort cache from `OnPrimaryClipChanged` when platform delivers events; **not** a guarantee; AutoSpeak OFF must not promote snapshot alone to ActiveText+Speak
- Share / ProcessText: headless entry preferred → ActiveText → Speak
- **No** continuous clipboard polling; **no** Accessibility-as-clipboard-reader requirement; **no** clipboard daemon

### AutoSpeak
- **Best-effort only** when Android/OEM delivers clipboard change events
- Platform limitation is **not** treated as a SeeLess architectural defect to “fix” with polling/FGS hacks

### Smart Bubble / Sidebar
- Runtime owner: **SmartSidebarOverlayManager**
- Edge dock + DockRestore; **no** `FLAG_LAYOUT_NO_LIMITS` for half-retract (width shrink)
- **HIT_PADDING_DP = 28** while docked
- Primary tap = capture in the current bubble mode — Speak mode: **Capture + Speak**; Fast Read mode: focused capture → open Read Lite (not Pause/Resume)
- Expand menu structure **LOCKED** ("Use Bubble For: Speak / Fast Read" toggle first, then "Speak From Clipboard" / "Read From Clipboard", STOP, Replay, Translate, Summarize, Hide, Open app)
- Translate/Summarize may be feature-flag incomplete — do not delete slots
- Auto-tuck 3s after no touch (tuck, not hide); menu close also schedules the 3s tuck; 8-minute auto-hide deleted
- Two positions (concept, future): edge sidebar now; free bubble later (drag off the edge → free; drag to the edge → sidebar)

### Reader (RSVP) — Fast Read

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
25/30/35/40/50/60/75/100), chunk size in words per slide (slider 1–6), style
Focus, around-text on, Reader speaker off. Details + settled names → `docs/FEATURES/FAST_READ.md`.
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

### Playback
- PlaybackController owns session; SpeechProvider synthesizes only
- MediaSession + FGS for Preparing/Playing/Paused as implemented
- Seek: **not** implemented as Free Plan capability

### Providers
- Provider-first: SeeLess selects engine; **provider apps own voices**
- Discovery via platform TTS engines; Google TTS package `com.google.android.tts` is default install path
- Long text: **TtsTextChunker** (0.9.5+)

### Themes
- System / Light / Dark / **Pure Dark** (Dark surfaces + page background `#000000`)
- DEV-only **Dark Theme: Custom Background** = Dark + HEX page background override (not a 5th user theme)

### Icon
- Visual masters: `assets/icon/SeelessAI-ICON-base-{512,1024}.png` (content = ICON2; filenames stable)
- Adaptive v5: derived inset foreground (~66/108 safe zone), background `#7024C7`
- Play Store icon from 512 master

### Explicit non-goals (current)
- History / Saved Text library
- Guaranteed background clipboard interception
- Chat-head permanent assistant
- Merging AI Provider into SpeechProvider
- Play Billing production unlock (DEV entitlement only)

### Canonical companion
Prefer `docs/ARCHITECTURE.md` for condensed SOT; keep this file for long-form design narrative aligned to the same source.
