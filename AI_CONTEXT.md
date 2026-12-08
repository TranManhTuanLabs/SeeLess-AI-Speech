🧠 AI_CONTEXT.md

Project: SeeLess AI Speech
Status: DOCUMENTATION BASELINE aligned to source 0.9.12
Product versionName: 0.9.12-FreePlan-Stable-Release-OK
versionCode: 40
Source checkpoint: 0.9.12-FreePlan-Stable-Release-OK-Icon2-v1
Last Updated: 2026-12-09
Document Role: Current product context — authoritative agent contract  
**New agent start:** `docs/AGENT_HANDOFF.md` → then this file → `docs/PROJECT_STATE.md`.  
**If source and docs conflict → source is truth; update docs after verification.**

⸻
## Identity

Project: SeeLess AI Speech  
Internal / Repo: SeeLess-AI-Speech  
Package: `com.seeless.ai.speech`  
Play name: SeeLess AI Speech: Text to Speech  
Short: Turn any text into voice. Listen anywhere with AI Smart Bubble.

## Vision
AI Text to Speech layer for Android. Clipboard-first / focused capture, Smart Bubble, provider-first TTS.

## Current baseline (gates)

| Gate | Status |
|------|--------|
| SOURCE | PASS |
| PREBUILD | ENV_UNAVAILABLE |
| APK_BUILD | NOT_RUN (docs checkpoint) |
| DEVICE_TEST | NOT_STARTED |
| Play published | NO |

Stable **source** baseline ≠ APK verified ≠ device-tested ≠ Play live.

-----

## December 2026 catch-up (added 2026-12-09 — this file was stale at 2026-11-29)

- **Fast Read merged to main 2026-12-01** (PR #1, `7b3c9dd`; Tests #41 + Build #42 green on main; pre-release `v0.9.12-preview-1`). Main now includes Fast Read (Focus 1/2 + Basic 1/2 styles, Lite overlay, Smart Bubble tap-to-read). Lite improvements continue on branch `feature/lite-overlay-improvements` (rounds #2–#6, round C, dictionary Custom Tab commit 1); round #6 CI was red at last check (Tests #83 + Build #84) — not re-verified since, do not claim green.
- **Baseline Build #131 (2026-12-03):** branch `feature/lite-overlay-improvements` at `a6303537` — all round #6 + follow-up work, both 5 s timers at 6 s, panel UI frozen. Baseline confirmation (Build #131 green + Manh live test) is **not verified** — do not claim it confirmed.
- **Branch pre-release rule (2026-12-04):** a green `feature/**` build publishes its own pre-release (`v<version>-<run>-branch`); workflow-only changes no longer trigger CI (`.github/workflows/**` in `paths-ignore`).
- **Dictionary:** links row (Oxford / Cambridge / Google / YouGlish / Cambridge Vi) opens in a Chrome Custom Tab (commit 1); direction decided 2026-12-07 — embedded WebView is main/default, Custom Tab stays a choice in Full, Lite is WebView only. The real embedded WebView is **not implemented yet** (choosing WebView currently opens the external browser).
- **Research 2026-12-07** (commit `71bcafd0`, branch `feature/dictionary-custom-tab`): dictionary APK report (`docs/RESEARCH/BAO-CAO-TU-DIEN-APK.md`), T2S 75-feature inventory (`docs/RESEARCH/T2S_FEATURE_INVENTORY.md`), autoswitch research (`docs/RESEARCH/AUTO_SWITCH_VOICE_ANDROID.md` — word highlight via `onRangeStart` is engine-dependent).
- **T2S plan items 2026-12-09** (commit `36b507eb`): `FEAT-T2S-READ-FROM-WORD` + `PLAN-T2S-PORT-LIST` in `docs/TASK_QUEUE.md` — awaiting Manh's re-test of the T2S app to specify which features to port.
- **OCR screen translate + Circle to Search (deferred specs, 2026-12-09):** `FEAT-OCR-SCREEN` — Lens-style in-place overlay, self-captured (no Intent opens Lens Translate mode); Xiaomi HyperOS 3 changelog says its Translate app does "continuous translation as you scroll" (second-hand — the Xiaomi APK could not be downloaded). The live scroll & re-translate model is a Pro feature on TransPeek (flag-gated, one-time purchase). `FEAT-CIRCLE-SEARCH` — same overlay screen as `FEAT-OCR-SCREEN`: circle a region → image search via Lens `ACTION_SEND`; PC deferred. Shared design home: TransPeek mac repo `docs/RESEARCH/screenshot-capture/report.md` §7.
- **`docs/MASTER_PLAN.md` updated to v0.7 (2026-12-09)** with a "Status by feature" section (highlight, word-sync, OCR, TTS, auto-switch, RSVP — mac vs Android).

-----

## CANONICAL ARCHITECTURE SUMMARY

```
Capture Sources (clipboard event | focused Activity | Share | ProcessText | manual)
    ↓
Capture pipeline + LatestClipboardSnapshot (observation cache)
    ↓
ActiveText (session — not History)
    ↓
Smart Bubble / Sidebar interaction
    ↓
PlaybackController
    ↓
SpeechProvider (Android TTS + chunker)
```

- Clipboard is **one** capture source; focused `ClipboardCaptureActivity` is the reliable read path.
- Smart Bubble is **core product interaction**, not decoration.
- **Presentation** (`Hidden` / `EdgeIdle` / `Active` / `Expanded`) ≠ **playback** (`Idle`…`Error`).
- **Invariant:** Playing or Paused → presentation **Active (Docked)**.
- Primary Bubble **tap** = Capture+Speak — **never** Pause/Resume.
- AutoSpeak = **best-effort** only (no guaranteed background interception).
- M1 focused capture **DONE** (0.8.4); M2 AutoSpeak path exists as best-effort — no big-bang rewrite.

Deep dive: `docs/ARCHITECTURE.md`, `docs/PROJECT_STATE.md`, `docs/STRUCTURE_MAP.md`.


1. Project Documentation Map

Canonical tree (must match the repository; update this map in the same change when docs are added/removed/renamed):

```
/
├── AGENTS.md
├── AI_CONTEXT.md
├── README.md
├── BUILD.md
├── BUILD_FROM_ZERO.md
├── BUILD_STATUS.md              # root gates snapshot
├── .github/workflows/           # CI: test.yml, build.yml, release.yml (see docs/GIT-CI-BUILD-SETUP.md)
└── docs/
    ├── AGENT_HANDOFF.md         # NEW AGENT ENTRY
    ├── GIT-CI-BUILD-SETUP.md    # Git + CI + build setup & intervention log
    ├── MASTER_PLAN.md
    ├── ARCHITECTURE.md
    ├── ARCHITECTURE-old-chatGPT-initial.md
    ├── PROJECT_STATE.md
    ├── TASK_QUEUE.md
    ├── CHANGELOG.md
    ├── STRUCTURE_MAP.md
    ├── PRIVACY.md
    ├── RELEASE_CHECKLIST.md
    ├── PLAY_STORE_READINESS.md
    ├── UI_DESIGN.md
    ├── CLOUD_TTS_ARCHITECTURE.md
    ├── SMART_BUBBLE_EVOLUTION.md
    │
    ├── DESIGN_SYSTEM/
    │   ├── APP_DESIGN_LANGUAGE.md
    │   ├── COLOR_THEME.md
    │   ├── ICON_GUIDELINE.md
    │   └── COMPONENT_LIBRARY.md
    │
    ├── UX/
    │   ├── APP_UX_OVERVIEW.md
    │   ├── MAIN_NAVIGATION_UX.md
    │   ├── HOME_UX.md
    │   ├── SPEAK_UX.md
    │   ├── VOICE_UX.md
    │   ├── SETTINGS_UX.md
    │   └── SMART_BUBBLE_UX_SPEC.md
    │
    ├── FEATURES/
    │   ├── TEXT_CAPTURE.md
    │   ├── SPEECH_ENGINE.md
    │   ├── SPEECH_PLAYER.md
    │   ├── SMART_BUBBLE.md
    │   ├── SMART_SIDEBAR.md
    │   ├── SETTINGS.md
    │   ├── FAST_READ.md
    │   └── READER_SPEC.md
    │
    ├── STATE_MACHINE/
    │   ├── SMART_BUBBLE_STATE.md
    │   └── SPEECH_SESSION_STATE.md
    │
    ├── CONTRACTS/
    │   ├── PLAYBACK_CONTROLLER.md
    │   ├── SPEECH_PROVIDER.md
    │   ├── AI_PROVIDER.md
    │   └── TEXT_CAPTURE.md
    │
    ├── RESEARCH/
    │   └── INLINE_SPEAK_PROTOTYPE.md
    │
    └── ADR/
        └── README.md
```

Documentation ownership:

* AGENTS.md → agent operating rules + documentation maintenance rules
* AI_CONTEXT.md → product context, canonical architecture summary, **this map**
* GIT-CI-BUILD-SETUP.md → Git + CI + build setup, Manh's standing CI rules, intervention log
* MASTER_PLAN.md → roadmap (M1 / M2)
* PROJECT_STATE.md → current factual state and validation gates
* TASK_QUEUE.md → actionable upcoming work
* ARCHITECTURE.md → technical structure and boundaries
* CHANGELOG.md → meaningful history
* DESIGN_SYSTEM/ → visual language and component rules
* UX/ → user flows and interaction specifications
* FEATURES/ → feature-level behavior
* STATE_MACHINE/ → formal presentation/session state machines (Bubble, speech session)
* CONTRACTS/ → technical interfaces; **PLAYBACK_CONTROLLER owns playback states**
* RESEARCH/ → research notes (not product contracts)
* ADR/ → architectural decision records only when required
* Changelog SOT: `docs/CHANGELOG.md` (includes historical WEB_REPORT migration)

Do **not** maintain a second full-tree index (e.g. STRUCTURE_MAP). Do **not** create isolated docs outside this map.


⸻

2. Product Identity

SeeLess AI Speech - Text to speech is a lightweight Android speech utility designed to turn captured text into speech with minimal interruption to the user’s current activity.

The product is built around a simple principle:

Speech should feel like a system capability, not another application.

The app should help users listen to text without requiring them to stay inside a dedicated reading application.

⸻

3. Product Vision

Core experience:

See text
   ↓
Copy text
   ↓
Text is captured
   ↓
Smart Bubble appears
   ↓
Tap
   ↓
Speech starts
   ↓
Bubble collapses / edge-docks
   ↓
Playback continues
   ↓
User continues what they were doing

The product prioritizes:

* minimal interaction
* fast speech startup
* contextual UI
* lightweight background behavior
* system-integrated playback
* multiple speech engines/providers
* future contextual text actions

The app should feel closer to a system utility than a traditional TTS application.

Related documents:

* docs/MASTER_PLAN.md
* docs/ARCHITECTURE.md
* docs/UX/APP_UX_OVERVIEW.md

⸻

4. Core Capture Model

Capture is **source-agnostic**. Clipboard is **one** capture source (the primary daily path), not the whole architecture.

```
Capture Sources
  (ClipboardChanged | Manual Clipboard Capture | ShareText | ProcessText | AccessibilitySelection | future)
        ↓
Capture Event Engine
        ↓
ActiveText
        ↓
Smart Bubble + Speech / Playback Controller
```

**Runtime note (Xiaomi v0.8.0):** event-driven clipboard read (`focusedGesture=false`) may succeed while overlay manual read (`focusedGesture=true`) is blocked. M1 direction: ClipboardChanged may update a latest-clipboard snapshot only; Smart Bubble tap promotes latest available clipboard → ActiveText → Speak. ClipboardChanged must not auto-Speak in M1.

**M1 (DONE):** user-triggered focused capture + Share / ProcessText headless; AutoSpeak OFF.  
**M2 (CLOSED):** AutoSpeak ON = best-effort when Android exposes clipboard change events; same focused pipeline; no guarantee of cross-app interception.

Continuous uncontrolled background clipboard polling is forbidden.  
Do not chase background clipboard reliability (polling, Accessibility AutoSpeak, OEM hacks).

Detailed platform behavior:
* docs/ARCHITECTURE.md
* docs/FEATURES/TEXT_CAPTURE.md
* docs/CONTRACTS/TEXT_CAPTURE.md


⸻

5. Active Text — Not History

The product intentionally does not maintain a traditional text history.

There is no core:

* History
* Saved Text
* Text Library

The app is not a note-taking or text-storage application.

However, the currently captured text may remain available temporarily as Active Text so that contextual actions can operate on it.

Captured Text
      ↓
   Active Text
      ↓
  Current Session
      ↓
Action / Speech

Active Text is session-oriented, not persistent storage.

When the relevant session ends, the text may be released.

Contextual actions may later operate on ActiveText (e.g. Translate/Summarize placeholders in the expand menu). OCR / Explain are **not** current menu slots in 0.9.12 source. ActiveText must not become a History library.

Related documents:

* docs/FEATURES/TEXT_CAPTURE.md
* docs/FEATURES/SMART_BUBBLE.md
* docs/STATE_MACHINE/SMART_BUBBLE_STATE.md

⸻

6. Main App UX / UI

The current preferred main navigation is:

Home
  │
  ├── Speak
  │
  ├── Voice
  │
  ├── Other / Future features
  │
  └── Settings

The main app UI supports:

* English
* Vietnamese

The UI should remain:

* clean
* minimal
* modern
* native Android
* restrained
* speech-first

The visual direction is inspired by the simplicity and clarity of modern Apple-style product UX, while remaining appropriate for Android platform conventions.

Bottom navigation is the current preferred direction. Final structure may evolve during implementation and usability review.

Detailed UX belongs in:

* docs/UX/APP_UX_OVERVIEW.md
* docs/UX/MAIN_NAVIGATION_UX.md
* docs/UX/HOME_UX.md
* docs/UX/SPEAK_UX.md
* docs/UX/VOICE_UX.md
* docs/UX/SETTINGS_UX.md

Visual rules belong in:

* docs/DESIGN_SYSTEM/

⸻

7. Smart Bubble

**Smart Bubble is a CORE PRODUCT FEATURE and the PRIMARY CONTEXTUAL INTERACTION MECHANISM** of SeeLess AI Speech.

It is not merely a presentation layer, decorative UI, optional UX wrapper, or chat-head decoration.

It provides contextual interaction with:
* current ActiveText
* speech / playback session
* contextual actions (Expanded Features Menu)

Product character:
* temporary
* contextual
* lightweight
* minimally obstructive
* not permanent
* not a chat head
* not a full-time assistant
* not a full-screen UI

### Presentation states (0.9.12 implementation enum)

Product names map to source `BubbleUiState`:

| Product | Source enum |
|---------|-------------|
| Hidden | `Hidden` |
| Floating / Idle-Ready edge | `EdgeIdle` (half-retract) |
| Docked while Playing/Paused | `Active` |
| Expanded | `Expanded` |

(Legacy doc names Appearing/Floating/Docked remain conceptual; do not invent extra runtime states.)

### Playback states (separate)

Idle | Preparing | Playing | Paused | Stopped | Completed | Error

### Mandatory invariant

When playback is **Playing** or **Paused**, Bubble presentation **MUST** be **Active (Docked)**.  
Do not combine into one combined state name.

### Interaction (current source)

- **Primary tap (always):** Capture Clipboard Now → ActiveText → Speak from beginning — **never** Pause/Resume  
- **Long press:** Expand Features Menu (locked order below)  
- **Replay / Stop:** menu or Speak tab / MediaSession — not primary tap  
- Idle 8-min auto-hide: **removed 2026-12-01** (Manh: auto-hide fights app behavior, the user loses the interaction button). Bubble stays until the user hides it.

Detailed behavior: `docs/FEATURES/SMART_BUBBLE.md`, `docs/ARCHITECTURE.md`, `docs/STATE_MACHINE/*`

⸻

8. Expand Features Menu (LOCKED — 0.9.12 source)

Long press opens the expand menu. **Current locked order** (`SmartSidebarOverlayManager`):

```
Expand Features Menu
│
├── 🔊 Capture Clipboard Now     (IMPLEMENTED — same pipeline as primary tap)
├── ⏹️ STOP                      (IMPLEMENTED)
├── 🔁 Replay                    (IMPLEMENTED)
├── 🌐 Translate + Speak         (PLACEHOLDER — SHOW_INCOMPLETE_AI_MENU)
├── ✨ Summarize + Speak         (PLACEHOLDER — SHOW_INCOMPLETE_AI_MENU)
├── 🚫 Hide sidebar              (IMPLEMENTED)
└── 🫧 Open AI Speech 🍭         (IMPLEMENTED)
```

**HISTORICAL (do not treat as current menu):** older docs listed Replay-first plus OCR + Speak / Explain + Speak / “Other future actions”. Those are **not** 0.9.12 menu slots.

Incomplete Translate/Summarize may be hidden by feature flag; **do not delete architecture slots or reorder**.

Details: `docs/FEATURES/SMART_BUBBLE.md` · `docs/ARCHITECTURE.md`


⸻

9. Bilingual Speech

The app supports text containing both English and Vietnamese.

Language detection should be part of the text-processing/speech pipeline.

Conceptually:

Captured Text
      ↓
Language Detection
      ↓
Single / Mixed Language
      ↓
Speech Processing

Short Mixed-Language Text

If a short text contains both English and Vietnamese, the system may allow direct bilingual reading when the selected speech engine can handle it acceptably.

Example:

"Hello, hôm nay thời tiết rất đẹp."

The goal is to avoid unnecessary processing for short text.

Long Mixed-Language Text

For longer bilingual text, the system should be able to:

Long Mixed Text
      ↓
Language Segmentation
      ↓
English segments → suitable English engine
Vietnamese segments → suitable Vietnamese engine
      ↓
Continuous Playback

The appropriate engine/voice should be selected according to language capability.

Language detection must remain independent from any specific TTS provider.

The final synthesized segments should still behave as one coherent playback session.

Detailed technical behavior belongs in:

* docs/ARCHITECTURE.md
* docs/FEATURES/SPEECH_ENGINE.md
* docs/CONTRACTS/SPEECH_PROVIDER.md

⸻

10. Speech Architecture Direction

The product follows a provider-first speech architecture:

Text Capture
      ↓
Text Processing
      ↓
Speech / Action Orchestration
      ↓
PlaybackController
      ↓
SpeechProvider
      ↓
Audio Output

Potential speech providers may include:

* Android System TTS
* Google TTS
* local TTS engines
* Sherpa-ONNX
* cloud TTS providers
* other compatible providers

The exact provider ecosystem is an implementation/architecture concern.

The UX must remain independent from any particular provider.

Provider interfaces and boundaries belong in:

* docs/ARCHITECTURE.md
* docs/CONTRACTS/SPEECH_PROVIDER.md
* docs/FEATURES/SPEECH_ENGINE.md

⸻

11. Playback Model

PlaybackController is a core architectural boundary.

It coordinates speech playback independently from the Smart Bubble UI and remains separated from the specific speech provider.

Conceptually:

Action Orchestration
      ↓
PlaybackController
      ↓
SpeechProvider
      ↓
Playback Session
      ↓
Audio Output

Playback must remain independent from Smart Bubble visibility and state.

The speech session continues even when the Bubble is hidden or no longer visible.

The product should treat the speech session as an independent playback experience rather than as part of the Bubble UI lifecycle.

Detailed technical responsibilities and interfaces belong in:

* docs/ARCHITECTURE.md
* docs/CONTRACTS/PLAYBACK_CONTROLLER.md
* docs/STATE_MACHINE/SPEECH_SESSION_STATE.md
* docs/FEATURES/SPEECH_PLAYER.md

⸻

12. System Media / Dynamic Island

The app should integrate with standard Android media infrastructure.

Conceptually:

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

This allows supported devices and OEM interfaces to present their own media controls, dynamic notifications, or Dynamic Island-style experiences.

The product should not depend on a specific OEM implementation.

Examples may include:

* standard Android media controls
* Xiaomi / HyperOS dynamic media presentation
* Samsung system media UI
* OPPO / other OEM system UI

The core speech experience must remain functional even when an OEM does not provide a Dynamic Island-style interface.

OEM behavior is device-dependent and should be verified on real devices.

Detailed technical handling belongs in:

* docs/ARCHITECTURE.md
* relevant docs/ADR/

⸻

13. Accessibility Shortcut

A narrow Android Accessibility Shortcut is planned as a system entry point.

Its intended purpose is simple:

Accessibility Shortcut
        ↓
Read current Clipboard
        ↓
Speak
        ↓
PlaybackController
        ↓
System Media

The feature is intentionally limited.

It is not intended to become:

* a full screen reader
* OCR automation
* screen monitoring
* general accessibility automation
* a general-purpose accessibility assistant

The shortcut should provide a fast system-level way to speak the current clipboard content.

Detailed platform behavior and policy considerations belong in:

* docs/ARCHITECTURE.md
* relevant docs/ADR/
* future accessibility feature documentation

⸻

14. AI Direction

AI is a future extension of the speech pipeline, not the foundation of the core speech path.

The important architectural principle is:

AI handles text intelligence. TTS handles voice synthesis.

AI APIs should not be required to generate the final speech audio when an existing speech engine can do so.

Example: Summarize + Speak

Active Text
     ↓
Summarize + Speak
     ↓
AI Provider
     ↓
Summary Text
     ↓
Language Detection
     ↓
Speech Engine / SpeechProvider
     ↓
PlaybackController
     ↓
Audio Output

The AI API performs the summary only.

The resulting summary is passed to the app’s existing speech system.

This avoids unnecessary dependence on AI voice generation and unnecessary API/audio costs.

Other Contextual AI Actions

The same principle applies to future actions:

Translate + Speak
      ↓
AI / Translation
      ↓
Translated Text
      ↓
Speech Engine
Summarize + Speak
      ↓
AI
      ↓
Summary Text
      ↓
Speech Engine
Explain + Speak
      ↓
AI
      ↓
Explanation Text
      ↓
Speech Engine

AI features must remain optional and must not slow down or destabilize the core:

Capture → Speak

experience.

Technical AI boundaries belong in:

* docs/ARCHITECTURE.md
* docs/CONTRACTS/AI_PROVIDER.md
* relevant docs/FEATURES/

⸻

15. AI / API Settings

Settings should minimize manual configuration.

Conceptually:

Settings
  └── AI / API
        ├── Provider
        ├── API Key
        └── Model

The product should prefer automatic/default selection wherever possible.

User configuration should mainly be required for things such as:

* API key
* optional provider choice
* optional model override

AI/API configuration must not be required for basic speech functionality.

The core app must remain useful without an AI API configured.

Detailed settings UX belongs in:

* docs/UX/SETTINGS_UX.md

Technical configuration/security belongs in:

* docs/ARCHITECTURE.md
* relevant docs/ADR/

⸻

16. Product Is NOT

SeeLess AI Speech is intentionally not:

* a note-taking app
* a text-storage app
* a conventional ebook reader
* a PDF reader
* a browser
* a permanent floating assistant
* a full screen reader
* an OCR-first application
* a general accessibility automation platform
* a permanent chat head
* a large embedded AI application

These boundaries exist to prevent scope creep.

⸻

17. Product Principles

Speech-first

The primary job is:

Turn text into speech quickly.

Everything else supports this goal.

Minimal interruption

The user should be able to start speech and immediately return to the application they were using.

Contextual UI

UI should appear when useful and disappear or collapse when its job is done.

Provider independence

Speech UX should not depend on a single TTS engine.

AI independence

Core speech must work without AI.

AI should enhance text, not replace the speech architecture.

System integration

When Android or OEM system surfaces can provide an experience, prefer integrating with those surfaces rather than recreating them unnecessarily.

Small scope

Every feature should justify its existence against the core speech experience.

⸻

18. Important Constraints & Risks

Important platform and product risks include:

* Android clipboard access restrictions
* Android background execution restrictions
* overlay behavior
* foreground service lifecycle
* notification permission and behavior
* MediaSession lifecycle
* Accessibility Service lifecycle
* OEM battery optimization
* OEM background process killing
* OEM auto-start restrictions
* differences in system media UI
* TTS provider initialization/failure
* language detection accuracy
* mixed-language synthesis quality
* provider availability
* API failures
* API cost
* Google Play / Android policy requirements

Detailed technical handling belongs in:

* docs/ARCHITECTURE.md
* docs/CONTRACTS/
* docs/ADR/

⸻

19. Documentation System

Project knowledge must not depend on chat history.

AGENTS.md
    ↓
docs/AI_CONTEXT.md
    ↓
docs/MASTER_PLAN.md
docs/ARCHITECTURE.md
docs/PROJECT_STATE.md
docs/TASK_QUEUE.md
docs/CHANGELOG.md
docs/CONTRACTS/
docs/ADR/

Each document has one clear responsibility.

Document Roles

File	Responsibility
AGENTS.md	Agent operating rules
BUILD_FROM_ZERO.md	First-time setup/build guide
docs/AI_CONTEXT.md	Current product context
docs/MASTER_PLAN.md	Product roadmap
docs/ARCHITECTURE.md	Technical architecture
docs/PROJECT_STATE.md	Current implementation state
docs/TASK_QUEUE.md	Persistent task queue
docs/CHANGELOG.md	Meaningful project history
docs/UX/	UX flows and interaction specifications
docs/DESIGN_SYSTEM/	Visual language and component rules
docs/FEATURES/	Feature specifications
docs/STATE_MACHINE/	Formal state/transition behavior
docs/CONTRACTS/	Technical contracts
docs/ADR/	Important architecture decisions

Avoid unnecessary duplication.

If information belongs to another document, link to that document instead of copying large sections.

⸻

20. Living Document Rule

This document represents the current product context.

It should change when an important product decision changes.

It should not become a repository for implementation details that belong in:

* Architecture
* Contracts
* ADRs
* Project State
* Task Queue
* UX specifications
* Design System

There is no artificial hard line/context limit for this document.

The goal is not to make the file short.

The goal is:

One clear responsibility, useful context, minimal unnecessary duplication.

⸻

21. Current Project Status

**Factual runtime/source state (do not invent):**

* Development around **0.9.12-FreePlan-Stable-Release-OK** / versionCode **40**
* Checkpoint gates: SOURCE = PASS · PREBUILD = ENV_UNAVAILABLE · APK_BUILD = NOT_RUN · DEVICE_TEST = NOT_STARTED
* Last Xiaomi-validated APK: **0.9.12** preview-2 (Manh live-tested 2026-12-01) — do not reuse older logs as 0.9.12 evidence

**Roadmap (major product milestones):**

* **M1 — Usable Baseline** (**0.8.4**): AutoSpeak OFF, focused capture — **DONE** (Xiaomi DEVICE_TEST PASS)
* **M2 — AutoSpeak**: best-effort only when OS exposes clipboard events — **CLOSED** (no further chase)
* Current product version: **0.9.12** / versionCode **40** (Fast Read + Lite overlay)
* **1.0.0** is a future stable product milestone

Share / ProcessText headless (`TextCaptureEntryActivity`) is **PASS**.

Authoritative files:
* docs/PROJECT_STATE.md — current reality
* docs/TASK_QUEUE.md — next implementation target
* docs/MASTER_PLAN.md — roadmap
* docs/ARCHITECTURE.md — technical structure
* docs/TASK_QUEUE.md — executable tasks


⸻

22. Agent Orientation

Before making changes, an AI agent should understand:

1. The product vision in this document.
2. The technical architecture in docs/ARCHITECTURE.md.
3. The current implementation state in docs/PROJECT_STATE.md.
4. The current roadmap in docs/MASTER_PLAN.md.
5. The current task queue in docs/TASK_QUEUE.md.
6. Relevant UX specifications before modifying user-facing behavior.
7. Relevant feature specifications before implementing a feature.
8. Relevant state machines before modifying stateful behavior.
9. Relevant contracts and ADRs before modifying established interfaces or decisions.

Agents should not infer project decisions solely from chat history.

When a decision changes, update the appropriate project document so future agents can continue without relying on the original conversation.

⸻

23. Core Product Mental Model

```
USER
  │
  ▼
Capture Sources → Capture Event Engine → ActiveText
  │
  ▼
Smart Bubble (core interaction)  ←→  PlaybackController
  │                                      │
Floating / Expanded / Docked          Playing / Paused / Idle
  │
Speak / Pause / Resume / Replay / Stop
  │
Optional AI text actions on ActiveText (never merge AI into SpeechProvider)
```

M1 and M2 share this model; only the capture trigger and AutoSpeak differ.

## Milestone status (2026-09-11)
- M1 DONE: focused ClipboardCaptureActivity capture (0.8.4 Xiaomi PASS)
- Share / ProcessText headless PASS (TextCaptureEntryActivity)
- M2 CLOSED: AutoSpeak best-effort only; platform limitation, not a SeeLess bug
- Product version 0.9.12 / 40 — Fast Read + Lite overlay

## Provider Boundary Contract (0.9.3)

SeeLess does not manage voices internally. Provider apps own voice/language management.
SeeLess Settings selects the TTS engine only and may deep-link to the provider UI.

## Architecture ownership (2026-09-15)

SeeLess does **not** own clipboard interception.  
SeeLess owns explicit capture, focused clipboard access, and the speech pipeline.  
Background clipboard observation is optional / best-effort only.

M1: Smart Bubble stays available as capture entry (auto-hide timer removed 2026-12-01).
Do not reopen clipboard daemon / polling / Accessibility AutoSpeak as default work.

## Documentation map additions (0.9.10-dev)

- `docs/PLAY_STORE_READINESS.md` — Play listing / privacy / permissions readiness (docs only)
- `docs/CLOUD_TTS_ARCHITECTURE.md` — future optional cloud TTS (docs only)
- `docs/RESEARCH/AUTO_DETECT_LANGUAGE.md` — mixed-language research
- `docs/STRUCTURE_MAP.md` — pointer index (AI_CONTEXT remains canonical map owner)
