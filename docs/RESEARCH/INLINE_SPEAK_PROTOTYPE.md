# Inline Speak — Research & Prototype Notes (Phase 6)

**Status:** Research / prototype only — not full production  
**Date:** 2026-09-07

## Goal
Start speech from a text block without Clipboard → Bubble as the only path.

## Architecture rule (locked)
Must reuse: Action Orchestration → PlaybackController → SpeechProvider  
Must **not** create a second speech/playback pipeline.

## Feasibility topics (MASTER_PLAN)
- Android platform text-block detection
- Accessibility implications (must not become full screen reader)
- Rendering/injection mechanism
- Host app compatibility conflicts
- Play Store policy
- Performance

## Prototype approach in this build
`InlineSpeakProbe` documents a minimal API that:
1. Accepts an external text block string (from a future selection mechanism)
2. Creates/replaces ActiveText (Manual source)
3. Dispatches PlaybackCommand.Play through existing PlaybackController

No production UI injection into third-party apps is shipped in this phase.

## Exit criteria (phase)
Documented feasibility + reusable entry that does not fork the speech stack.  
Full production Inline Speak remains gated on device validation + policy review.
