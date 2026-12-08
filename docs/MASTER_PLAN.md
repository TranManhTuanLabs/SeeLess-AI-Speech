# 🚀 SeeLess AI Speech — Master Plan

Version: v0.7 (adds Fast Read merged to main + status by feature)
Status: Active — 0.9.12 baseline + Fast Read merged to main 2026-12-01; Lite improvements in progress on branch `feature/lite-overlay-improvements`; release preparation next
Based on: v0.6 / product 0.9.12-FreePlan-Stable-Release-OK (versionCode 40)
Project: SeeLess AI Speech
Last Updated: 2026-12-09

**Current product baseline:** `0.9.12-FreePlan-Stable-Release-OK` — stable **source** for release prep.  
**Fast Read (RSVP) merged to main** 2026-12-01 (PR #1, `7b3c9dd`; Tests #41 + Build #42 green; pre-release `v0.9.12-preview-1`; live-tested by Manh 2026-12-01).  
**Next phase:** Lite improvements (branch) + Play Store / release preparation (not feature redesign).  
See `docs/PROJECT_STATE.md` for gates (SOURCE / PREBUILD / APK_BUILD / DEVICE_TEST).

⸻

1. Project Vision

SeeLess AI Speech is a lightweight Android speech orchestration layer.

The product is designed to make speech feel like a system capability, not another application.

Core experience:

User sees text
      ↓
Copy text
      ↓
Clipboard capture
      ↓
ActiveText
      ↓
Smart Bubble appears
      ↓
Tap Speak
      ↓
Speech starts
      ↓
Bubble edge-docks
      ↓
Playback continues independently
      ↓
Speech ends
      ↓
Idle / Ready
      ↓
Replay available
      ↓
8 min inactivity
      ↓
Bubble hides

The product should feel:

* Lightweight
* Fast
* Contextual
* Non-intrusive
* Provider-independent
* Easy to use
* Invisible when not needed

⸻

2. Product Principles

2.1 Lightweight First

The application should:

* remain lightweight
* minimize battery usage
* avoid unnecessary background work
* avoid unnecessary dependencies
* avoid embedding large models unless explicitly approved
* keep basic speech functional without AI

⸻

2.2 Speech as a System Capability

The application should not behave like a traditional reader or note application.

It should allow the user to:

Copy
↓
Speak
↓
Return to what they were doing

The app should minimize interruption to the user’s original activity.

⸻

2.3 Clipboard-First

Clipboard is one capture source (the primary daily path). Capture is source-agnostic via the Capture Event Engine.

Secondary capture mechanisms include:

* ProcessText
* Share
* Accessibility Shortcut
* Future OCR
* Future contextual capture

The project must not design the core UX around continuous uncontrolled clipboard polling.



⸻

## Major Product Milestones (authoritative)

Do not treat every 0.7.x build as a separate major product milestone.

### M1 — Usable Baseline (target **0.8.0**)

- AutoSpeak: **OFF**
- User-driven: copy (may cache via ClipboardChanged) → tap Smart Bubble → Capture Clipboard Now (latest available) → ActiveText → Speak; ClipboardChanged must NOT auto-Speak in M1
- Also supported: Share → SeeLess → Speak; ProcessText → SeeLess
- Playback controls mandatory: Speak, Pause, Resume, Replay, Stop (must control **audio**, not only UI)
- Bubble primary tap: Capture Clipboard Now → ActiveText → Speak; Playing/Paused → Docked immediately; Pause/Resume on playback controls; long-press Expanded Menu; Share/ProcessText → Speak
- M1 may relax full Hidden lifecycle for the main manual flow
- Acceptance: SOURCE PASS + APK_BUILD PASS + DEVICE_TEST PASS on Xiaomi → then **M1 DONE**
- Do **not** mark M1 DONE without real device validation

### M2 — AutoSpeak (best-effort — CLOSED 2026-09-11)

- AutoSpeak: **ON** = best-effort trigger only when OS exposes clipboard change events
- Event-triggered: copy in another app → Capture Event Engine → ActiveText → Auto Speech (no Bubble tap required)
- Full contextual Bubble lifecycle including Hidden ↔ Appearing
- 0.9.x-dev remains DEVELOPMENT; 0.9.0 is M2 completion target (not automatically general production)
- **1.0.0** is a future stable product milestone; do not assume 1.0.0 = M2
- Acceptance (revised 2026-09-11): AutoSpeak is **best-effort** only when Android exposes clipboard change events. Do **not** require guaranteed cross-app interception. Platform limitation is expected, not a product defect. M2 chase of background clipboard reliability is **CLOSED**.

### Architecture continuity

M1 and M2 use the **same** Capture Event Engine → ActiveText → Smart Bubble → Playback pipeline.  
Do **not** big-bang rewrite between M1 and M2.

See: docs/ARCHITECTURE.md · AI_CONTEXT.md Canonical Architecture Summary

⸻

## Status by feature — what is done (updated 2026-12-09)

Branch note: statuses marked "main" refer to `main` (0.9.12 baseline + Fast Read PR #1). Statuses marked "branch" refer to `feature/dictionary-custom-tab` (dictionary work) and `feature/lite-overlay-improvements` (Lite / RSVP improvements) — not yet merged. The working queue is `docs/TASK_QUEUE.md`; this section is the summary, not the queue.

| Feature | Status | Evidence |
|---|---|---|
| Highlight | **Shipped on main (core); in progress on branch** | Word highlight driven by the voice via `TextToSpeech.onRangeStart` → `RangeStart` → `currentWordIndex` (`:reader` module, `WordPlayer` with one shared word pointer; PR #1, merged 2026-12-01, `7b3c9dd`). Tap-to-select word/line (highlight + orange bar) on branch `feature/lite-overlay-improvements`. Engine-dependent: Google TTS reports word positions well; Samsung/Xiaomi engines may report nothing or only sentence positions, so word sync can degrade to "advance on utterance end" on some engines (`docs/RESEARCH/AUTO_SWITCH_VOICE_ANDROID.md`, verdict). Per-word highlight inside other apps is not possible (Android exposes only whole-block frames there). |
| Word-sync | **Shipped on main** | Same mechanism as Highlight (PR #1, 2026-12-01; live-tested by Manh 2026-12-01). WPM timer driver as the fallback when the speaker is OFF (silent pacing). Architecture in `docs/ARCHITECTURE.md` §15.1 (2026-12-04). |
| OCR | **Not started (planned, spec only)** | No OCR engine in the app. OCR Screen Translate is a deferred spec in `docs/TASK_QUEUE.md` (`FEAT-OCR-SCREEN`, Manh 2026-12-04) + `docs/ARCHITECTURE.md` §19 + §33: capture the screen (MediaProjection or Accessibility `takeScreenshot()` API 30+), OCR, translate, overlay in place like Google Lens. Research 2026-12-01 proved no official Intent opens Lens in Translate mode. |
| TTS | **Shipped on main (core); in progress on branch** | System Android TTS behind a `SpeechProvider` abstraction (system Android TTS, Google engine, local, cloud — `docs/ARCHITECTURE.md` §15.1). One voice works both ways (Speak starting pauses Read and vice versa); the Reader speaker is one shared value across Lite + Full; tap in Fast Read mode auto-plays (PR #1, 2026-12-01). Lite speaker fixes + shared settings store in progress on branch `feature/lite-overlay-improvements` (rounds #2–#6; see `docs/PROJECT_STATE.md` for the latest round / CI state). |
| Auto-switch voice | **Research done; not started** | Research report `docs/RESEARCH/AUTO_SWITCH_VOICE_ANDROID.md` (2026-12-07): the mac design ports 1:1 (per-word language segmenter, one utterance + one voice per segment, queue upfront, one shared word cursor); SeeLess already has the seams (`SpeakListener.onRangeStart`, per-utterance `SpeakOptions.languageTag` / `voiceId`). Blocker: no Android TTS engine is guaranteed to report word timings. No implementation yet. |
| RSVP / Fast Read | **Shipped on main (core); in progress on branch** | Core merged to main 2026-12-01 (PR #1, `7b3c9dd`; Tests #41 + Build #42 green; pre-release `v0.9.12-preview-1`). `:reader` module (`RsvpEngine`, `TokenIndexMap`, `WordPlayer`); Lite overlay (floating mid-screen panel, topbar drag handle) + Smart Bubble (tap in Fast Read mode auto-plays). Four styles (Focus 1/2, Basic 1/2), horizontal-drag scrub, tap-to-select, and Lite improvements in progress on branch `feature/lite-overlay-improvements` (rounds #2–#6, round C). |

Mac status for the same features lives in the TransPeek repo, `docs/MASTER_PLAN.md` (§3 "Status by feature").

⸻

2.4 Smart Bubble as the Main UX Differentiator

Smart Bubble is contextual rather than permanently visible.

Feature ON
    ≠
Bubble Always Visible

The Bubble appears when relevant text/speech context exists.

It remains temporarily available for Replay after speech ends.

After 8 minutes of inactivity in Idle / Ready, it becomes hidden.

⸻

2.5 Provider-First Speech

The application owns the speech orchestration layer, not a single mandatory speech engine.

Conceptually:

SpeechProvider
├── Android System TTS
├── Google TTS
├── Local / Offline Providers
├── Cloud Providers
└── Future Providers

The basic speech experience must not depend on a specific provider beyond the initial baseline implementation.

⸻

2.6 AI and Speech Are Separate

AI
↓
TEXT
TTS
↓
VOICE
PlaybackController
↓
PLAYBACK

AI features produce text.

Speech providers synthesize that text.

PlaybackController manages playback.

AI must not become a mandatory dependency for basic speech.

⸻

3. Product Scope

Core Product

The initial product focuses on:

* Capture via Capture Event Engine (Clipboard, Share, ProcessText, …)
* ActiveText runtime context
* Smart Bubble
* Android System TTS
* PlaybackController
* Basic playback controls
* Replay
* Android MediaSession integration
* Foreground playback where required
* English + Vietnamese UI
* English/Vietnamese bilingual speech support

⸻

Future Product Extensions

Planned extension areas:

* Additional speech providers
* Provider fallback
* Translate + Speak
* Summarize + Speak
* Explain + Speak
* OCR + Speak
* Accessibility Shortcut
* Inline Speak
* Additional languages
* Offline speech
* OEM/system integrations
* Production UX refinement

⸻

4. Development Strategy

Human Role

Human = Product Owner / Architect.

The Human owns:

* Product vision
* UX decisions
* Architecture decisions
* Priorities
* Trade-offs
* Scope decisions
* Final approval

⸻

AI Agent Role

AI agents act as rotating developers/researchers.

Agents may:

* implement features
* write tests
* research platform behavior
* fix bugs
* review implementation
* maintain documentation
* update project state

Only one AI agent should actively modify the codebase at a time.

Agents must continue work from project documentation rather than relying on chat history.

⸻

5. Source of Truth

Git
 ↓
Code / History / Checkpoints
Documentation
 ↓
Project Knowledge / Architecture / UX / State / Contracts

Project documentation is the external memory of the development process.

Important documents:

AGENTS.md
AI_CONTEXT.md
ARCHITECTURE.md
MASTER_PLAN.md
PROJECT_STATE.md
TASK_QUEUE.md
CHANGELOG.md

Detailed knowledge is maintained in:

docs/
├── DESIGN_SYSTEM/
├── UX/
├── FEATURES/
├── STATE_MACHINE/
├── CONTRACTS/
└── ADR/

⸻

6. Scope Control

The current phase defines the active implementation scope.

Agents must not:

* implement future-phase features without approval
* add unrelated features
* refactor unrelated systems
* introduce unnecessary dependencies
* create parallel architecture for convenience
* bypass existing architecture boundaries

A feature outside the current phase requires:

1. Human Architect approval
2. MASTER_PLAN update when necessary
3. TASK_QUEUE entry
4. Relevant documentation update

⸻

7. Phase Overview

### Documentation Foundation (Pre-Implementation)

Implementation begins only after the documentation/specification foundation is complete.

The Documentation Foundation consists of these stages:

1. Project Control
2. Design System
3. UX Specifications
4. Feature Specifications
5. State Machines
6. Technical Contracts
7. Required ADRs
8. BUILD_FROM_ZERO.md
9. Final Documentation Consistency Review

This is a roadmap clarification only. It does not change product direction, architecture decisions, or locked content.

Only after stages 1–9 are complete does production code implementation begin under Phase 0.

### Implementation Phases

Phase 0
Foundation
    ↓
Phase 1
Core Speech MVP
    ↓
Phase 2
Smart Bubble & Playback Evolution
    ↓
Phase 3
Speech Provider Ecosystem
    ↓
Phase 4
AI Actions
    ↓
Phase 5
Accessibility Shortcut
    ↓
Phase 6
Inline Reading
    ↓
Phase 7
Production Polish

Phase boundaries may evolve through implementation and testing.

Note:

Provider abstraction is introduced during Phase 0/Phase 1 through contracts.

Phase 3 focuses on provider ecosystem expansion, resolver, fallback strategy, and additional implementations.

⸻

8. Phase 0 — Foundation 🏗️

Goal

Prepare the project for reliable AI-assisted development and implementation.

Tasks

* Repository initialization
* Documentation system
* Architecture
* Core contracts
* ADR structure
* Build workflow
* Initial project skeleton
* Git workflow
* Agent handover workflow

Documentation

Required:

AGENTS.md
AI_CONTEXT.md
README.md
BUILD_FROM_ZERO.md
docs/
├── ARCHITECTURE.md
├── MASTER_PLAN.md
├── PROJECT_STATE.md
├── TASK_QUEUE.md
├── CHANGELOG.md
├── DESIGN_SYSTEM/
├── UX/
├── FEATURES/
├── STATE_MACHINE/
├── CONTRACTS/
└── ADR/

Architecture

Finalize:

* Module boundaries
* Dependency direction
* Capture architecture
* Smart Bubble architecture
* Playback architecture
* Speech Provider architecture
* AI separation
* Lifecycle strategy

Contracts

Define initial contracts for:

* CapturedText
* ActiveText
* SpeechProvider
* PlaybackController
* Smart Bubble state
* Provider capabilities

Build Workflow

Establish:

* Debug build
* APK installation
* Basic CI
* Versioning
* Build documentation

Exit Criteria

Phase 0 is complete when:

* Architecture is approved
* Required contracts exist
* Repository builds
* Documentation structure exists
* Agent workflow is documented
* Initial project skeleton is ready

⸻

9. Phase 1 — Core Speech MVP 🎤

## Phase 1 Milestones

### Milestone 1A — Capture + Bubble Foundation

Goal:

Create the first runtime interaction path.

Flow:
Clipboard
↓
ActiveText
↓
Smart Bubble

Includes:

- Android project foundation
- Clipboard capture
- ActiveText creation
- Overlay permission
- Bubble appearance

Exit:

User can provide text and see the contextual Bubble.

---

### Milestone 1B — End-to-End Speech

Goal:

Complete the first usable speech pipeline.

Flow:
Clipboard
↓
ActiveText
↓
Smart Bubble
↓
Tap
↓
PlaybackController
↓
AndroidTTSProvider
↓
Audio Output

Includes:

- PlaybackController
- AndroidTTSProvider
- Basic playback lifecycle

Exit:

User can reliably copy text and hear speech output.

Goal

Create the first reliable end-to-end speech experience.

Target:

Copy text
↓
Clipboard capture
↓
ActiveText
↓
Smart Bubble
↓
Tap
↓
Android TTS
↓
PlaybackController

1.1 Android Project

Implement:

* Kotlin Android project
* Gradle structure
* Initial modules
* Dependency boundaries

Acceptance Criteria

* Project builds
* APK installs
* Application launches successfully

⸻

1.2 Clipboard Capture

Implement the platform-compatible capture strategy (Clipboard as one source; Capture Event Engine shared pipeline).

Requirements:

* controlled clipboard access
* no uncontrolled continuous polling
* clipboard → ActiveText
* changed clipboard value → new session
* empty/invalid clipboard handling

Acceptance Criteria

* copied text can enter the application
* ActiveText is created correctly
* clipboard restrictions are respected

⸻

## 1.3 Smart Bubble MVP

Goal:

Create the first minimal contextual Bubble experience required for end-to-end speech.

Phase 1 Smart Bubble scope:

Implement:

- Overlay permission flow
- Bubble creation
- Floating presentation
- Basic contextual visibility
- Tap interaction
- Basic Docked state when speech starts

Initial interaction:
ActiveText
↓
Smart Bubble appears
↓
User taps
↓
Speech starts
↓
Bubble transitions to basic Docked state

Phase 1 does NOT include:

- Full Bubble state machine
- Idle / Ready state
- Replay behavior
- 8-minute inactivity timeout
- Long press Features Menu
- Advanced gestures
- Edge docking refinement

Those belong to:

Phase 2 — Smart Bubble & Playback Evolution

Acceptance Criteria:

- Bubble appears after valid text capture
- Bubble does not remain permanently visible
- Tap starts speech
- Bubble can transition into a minimal docked presentation during playback

⸻

1.4 PlaybackController

Implement:

* playback session
* Play
* Pause
* Resume
* Stop
* Completion
* basic error handling

Initial conceptual states:

Idle
Preparing
Playing
Paused
Completed
Error
Stopped

Acceptance Criteria

* playback lifecycle works
* Bubble and playback are independently controlled
* hiding the Bubble does not terminate active playback

⸻

1.5 Android TTS Provider

Initial provider:

AndroidTTSProvider

Support:

* Speak
* Stop
* speech rate
* voice selection where supported
* provider errors

Acceptance Criteria

* text is spoken
* speech rate works
* provider errors are handled safely

⸻

Phase 1 Exit Criteria

The following works reliably on a real Android device:

Copy
↓
Bubble
↓
Tap
↓
Speech
↓
Playback

This is the first usable MVP.

⸻

10. Phase 2 — Smart Bubble & Playback Evolution ✨

Goal

Make the core interaction contextual, lightweight and reliable.

Smart Bubble

Implement the approved lifecycle:

Hidden
↓
Appearing
↓
Visible / Floating
↓
Speaking
↓
Docked while Playing (presentation=Docked, playback=Playing)
↕
Paused
↓
Idle / Ready
↓
Hidden

Implement:

* Tap
* Long press
* Drag
* Edge docking
* Pause / Resume
* Replay
* Features Menu foundation
* 8-minute Idle / Ready timeout

ActiveText

Implement:

* temporary runtime context
* session replacement
* Replay window
* release after timeout where appropriate
* no persistent History/Saved Text

System Playback

Implement/refine:

* Foreground Playback Service
* MediaSession
* MediaStyle Notification
* system playback controls

Acceptance Criteria

* Bubble behavior matches the state machine
* Replay works during Idle / Ready
* timeout occurs only in Idle / Ready
* playback survives Bubble hiding
* no permanent floating UI exists

⸻

11. Phase 3 — Speech Provider Ecosystem 🔌

Goal

Make speech engines interchangeable.

Tasks

Finalize:

SpeechProvider
ProviderCapabilities
ProviderResolver
Fallback

Potential providers:

* Android System TTS
* Google TTS
* Local/offline providers
* Hayai
* Sherpa-ONNX
* Cloud TTS providers

Provider implementation priority may change based on real device testing and available integrations.

Acceptance Criteria

* provider abstraction works
* providers expose compatible capabilities
* provider selection is centralized
* fallback does not leak provider-specific logic into the UI
* basic speech remains functional without optional providers

⸻

12. Phase 4 — AI Actions 🤖

Goal

Add contextual text intelligence without coupling AI to speech synthesis.

Features

Initial candidates:

* Translate + Speak
* Summarize + Speak
* Explain + Speak
* Future contextual actions

Architecture:

ActiveText
↓
AI Provider
↓
Text Result
↓
Language Processing
↓
SpeechProvider
↓
PlaybackController

AI Configuration

Support:

* Provider
* API Key
* Model

AI is optional.

Acceptance Criteria

* AI features return text
* generated text uses the existing speech pipeline
* basic speech works without AI
* API keys are not hardcoded
* AI failures do not break core speech

⸻

13. Phase 5 — Accessibility Shortcut ♿

Goal

Provide a narrow system entry point for speech.

Target:

Accessibility Shortcut
↓
Clipboard / supported current text
↓
ActiveText
↓
Speak
↓
PlaybackController

This feature is intentionally limited.

It must not become:

* a screen reader
* screen monitoring system
* OCR automation engine
* general accessibility assistant
* general-purpose automation layer

Acceptance Criteria

* shortcut can trigger the existing speech pipeline
* no second playback architecture is introduced
* Android accessibility requirements are respected
* Play Store policy is reviewed before release

⸻

14. Phase 6 — Inline Reading / Inline Speak 📖

Goal

Important:

Inline Speak starts as a research and prototype phase.

The project must validate:

- Android technical feasibility
- Text-block detection approach
- Accessibility implications
- Compatibility limitations
- Play Store policy requirements

Full production implementation should only begin after prototype validation.

Allow speech to start directly from a text block without requiring the Clipboard → Smart Bubble flow.

Concept:

Text Block
↓
Inline Speak
↓
ActiveText / Current Context
↓
Action Orchestration
↓
PlaybackController
↓
SpeechProvider

This is a strategic future feature and may significantly strengthen the product against dedicated reading/TTS applications.

Research Before Implementation

Evaluate:

* Android 16 platform capabilities
* text-block detection
* accessibility requirements
* rendering/injection mechanism
* compatibility
* Play Store policy
* performance
* interaction conflicts with host applications

Architecture Rule

Inline Speak must reuse:

Action Orchestration
↓
PlaybackController
↓
SpeechProvider

It must not create a second speech or playback pipeline.

Exit Criteria

A technically reliable and policy-compliant inline reading interaction is demonstrated on supported applications/devices.

⸻

15. Phase 7 — Production Polish 🚀

Goal

Prepare the application for production release.

Performance

Measure:

* Bubble appearance latency
* Speech startup latency
* playback reliability
* battery usage
* memory usage
* service reliability

UX

Refine:

* onboarding
* permissions
* Bubble behavior
* settings
* error feedback
* voice selection
* bilingual experience

Detailed UX specifications belong in:

docs/UX/

Visual rules belong in:

docs/DESIGN_SYSTEM/

Device Compatibility

Test across representative:

* Xiaomi / HyperOS
* Samsung
* OPPO
* Vivo
* other supported Android devices

Evaluate:

* overlay restrictions
* battery optimization
* background restrictions
* notification behavior
* MediaSession behavior
* TTS engine differences

Release

Prepare:

* release build
* signing
* versioning
* Play Store metadata
* privacy documentation
* production monitoring strategy

⸻

16. UX / UI Planning Strategy 🎨

UX/UI is not owned by ARCHITECTURE.md.

Architecture defines technical boundaries.

UX/UI is maintained separately:

docs/
├── DESIGN_SYSTEM/
└── UX/

DESIGN_SYSTEM

Defines:

* visual language
* colors
* typography
* icons
* reusable components
* visual consistency

UX

Defines:

* user flows
* screen behavior
* navigation
* interactions
* Bubble behavior
* onboarding
* feature-specific UX

MASTER_PLAN

Defines:

* when UX work happens
* which UX features belong to each phase
* UX-related acceptance criteria

This separation should be maintained throughout development.

⸻

17. Testing Strategy 🧪

Testing is part of implementation, not a final-phase activity.

Phase 0–1

Minimum:

* project build test
* domain unit tests
* clipboard testing
* Smart Bubble manual testing
* Android TTS testing
* PlaybackController testing
* real-device testing

Phase 2+

Add:

* fake SpeechProvider tests
* provider contract tests
* playback regression tests
* state machine tests
* MediaSession tests
* bilingual segmentation tests
* AI action tests
* Accessibility tests
* OEM/device tests

100% coverage is not required.

Behavioral correctness and regression prevention are more important than arbitrary coverage targets.

⸻

18. Definition of Done ✅

A task is complete only when applicable criteria are satisfied.

Code

* Implementation complete
* Architecture boundaries respected
* Code reviewed

Testing

* Build succeeds
* Relevant tests pass
* Real-device behavior verified where required
* Regression checked

Documentation

Relevant documentation updated:

* PROJECT_STATE.md
* TASK_QUEUE.md
* CHANGELOG.md
* Feature / UX / Contract / State docs when affected

Git

A meaningful commit is created.

Example:

feat(bubble): add idle replay behavior

⸻

19. Phase Exit Criteria

A phase cannot be considered complete merely because code exists.

Each phase must satisfy:

Implementation
      +
Testing
      +
Documentation
      +
Real-world validation where applicable
      +
Git checkpoint
      ↓
Phase Complete

If exit criteria are not met, the phase remains active.

⸻

20. Risk Register ⚠️

Risk	Level	Mitigation
Android clipboard restrictions	🔴 High	Controlled platform-compatible capture strategy
OEM background restrictions	🔴 High	Foreground playback service + device testing
Overlay restrictions	🔴 High	Clear permission onboarding + fallback behavior
TTS provider failure	🟠 Medium	Provider abstraction + fallback
Bilingual speech quality	🟠 Medium	Capability model + language segmentation
Accessibility policy	🟠 Medium/High	Narrow scope + policy review before release
Inline Speak compatibility	🔴 High	Dedicated research phase before implementation
Cloud API cost	🟠 Medium	Optional AI + user-controlled provider/API
Scope creep	🔴 High	Strict phase scope + Human approval
AI agent context loss	🔴 High	Mandatory project-state/handover documentation
Architecture drift	🟠 Medium/High	Contracts + ADR + architecture review
OEM behavior variance	🟠 Medium	Real-device testing matrix

⸻

21. Related Documents

* AGENTS.md — Agent operating rules
* AI_CONTEXT.md — Current product context
* docs/ARCHITECTURE.md — Technical architecture
* docs/PROJECT_STATE.md — Current reality
* docs/TASK_QUEUE.md — Executable tasks
* docs/CHANGELOG.md — Meaningful history

⸻

End of MASTER_PLAN.md
