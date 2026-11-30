# CONTRACTS/PLAYBACK_CONTROLLER.md

**Project:** SeeLess AI Speech  
**Version:** 0.2  
**Status:** LOCKED  
**Last Updated:** 2026-09-11  
**Document Role:** PlaybackController technical contract **and** playback state ownership

---

## 1. Purpose

Define playback orchestration independent of any specific SpeechProvider and independent of Smart Bubble UI lifecycle.

This contract **owns** the playback state set and M1 control requirements. A separate `PLAYBACK_STATE.md` is not maintained.

---

## 2. Dependency direction

```
Text / ActiveText / action result
        ↓
PlaybackController (session orchestration)
        ↓
SpeechProvider (synthesis only)
        ↓
Audio output + MediaSession / system surfaces
```

(Align with ARCHITECTURE.md; do not invert provider ownership.)

---

## 3. Playback states (canonical)

| State | Meaning |
|-------|---------|
| Idle | No active session audio path |
| Preparing | Starting synthesis / session |
| Playing | Audio outputting |
| Paused | Session paused; may resume |
| Stopped | Explicit stop |
| Completed | Natural end of utterance/session |
| Error | Provider/session failure |

These are **playback** states only. Bubble **presentation** states (Hidden / Appearing / Floating / Expanded / Docked) are separate — see FEATURES/SMART_BUBBLE.md and STATE_MACHINE/SMART_BUBBLE_STATE.md.

### Invariant

When playback is **Playing** or **Paused**, Bubble presentation **MUST** be **Docked**.

---

## 4. Responsibilities

- Create/manage speech session
- Speak / Pause / Resume / Stop / Replay
- Track session state (table above; related: SPEECH_SESSION_STATE where session framing differs)
- Coordinate with SpeechProvider
- Integrate MediaSession / foreground service as required
- Propagate errors

---

## 5. Non-responsibilities

- Rendering Smart Bubble
- Choosing AI models
- Clipboard polling
- Persisting History / Saved Text

---

## 6. Bubble independence

Bubble hide/show must not implicitly stop playback solely due to UI visibility.

---

## 7. M1 control contract

Controls must change **actual audio/session**, not UI alone:

| Control | Required behavior |
|---------|-------------------|
| Speak | Start (or restart) speech for current ActiveText |
| Pause | Pause actual audio |
| Resume | Resume **current** session when the provider/session model allows — not a silent UI-only toggle |
| Replay | Speak current ActiveText from the beginning while still valid |
| Stop | Stop audio; keep ActiveText unless a higher-level contract explicitly requires release |

UI icon change alone is **not** PASS.

---

## 8. Related

FEATURES/SPEECH_PLAYER · STATE_MACHINE/SPEECH_SESSION_STATE · CONTRACTS/SPEECH_PROVIDER · FEATURES/SMART_BUBBLE · ARCHITECTURE
