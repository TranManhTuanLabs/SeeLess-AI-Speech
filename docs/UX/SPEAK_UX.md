# 🗣️ SPEAK_UX.md

**Project:** SeeLess AI Speech  
**Version:** 0.1  
**Status:** LOCKED
**Last Updated:** 2026-09-07  
**Document Role:** Speak screen UX

**Depends on:** APP_UX_OVERVIEW.md

---

## 1. Purpose

Define the Speak screen: manual text entry / paste, primary Speak action, relationship to ActiveText and PlaybackController, without contradicting clipboard-first architecture.

---

## 2. Role of Speak Screen

Clipboard → Smart Bubble remains the **primary** path.

Speak screen is an alternate / supportive path for:

- Pasting text manually
- Typing short text
- Speaking when the user is already inside the app
- Inspecting current ActiveText if still available

**Current product notice (under Latest Clipboard Snapshot):**

> This screen is for testing and debugging app features and modules, not for primary use.

It must not replace or weaken the clipboard-first model.

---

## 3. Core Elements

| Element | Role |
|---------|------|
| Text field | Paste or type content |
| Primary Speak action | Start speech on the current text |
| Speech status | Preparing / Playing / Paused / Error (restrained) |
| Optional clear / edit | Manage the field content |
| Link to Voice | Change voice/engine when needed |

---

## 4. ActiveText Relationship

- Submitting Speak from this screen creates a new ActiveText context or explicitly replaces the current one according to product rules
- Speak screen should not invent a persistent history of past submissions
- If a Bubble session is already active, behavior must remain consistent with PlaybackController (avoid duplicate conflicting sessions; exact policy in contracts / state machine)

---

## 5. Interaction Flow (Happy Path)

```
Open Speak
  ↓
Paste or type text
  ↓
Tap Speak
  ↓
Text → ActiveText / session
  ↓
PlaybackController + SpeechProvider
  ↓
Audio output (+ system media as applicable)
```

User may leave the screen while playback continues.

---

## 6. Error & Empty States

- Empty text: Speak disabled or gentle prompt
- Provider failure: clear message + retry path
- Permission issues: direct user to resolve (overlay / notification as relevant)

---

## 7. Explicit Avoidances

- Auto-saving every spoken text into a library
- Complex multi-document editor UX
- Competing permanent mini-player that fights system media controls

---

## 8. Status

**LOCKED**

**Related:** APP_UX_OVERVIEW · VOICE_UX · FEATURES/TEXT_CAPTURE · FEATURES/SPEECH_PLAYER · CONTRACTS/PLAYBACK_CONTROLLER


---

## Speak tab role (contract alignment 2026-09-10)

Keep Speak tab intentionally simple. It is also an **internal test/debug surface** for:

ActiveText · capture · TextNormalizer · TTS provider · Speak/Pause/Resume/Replay/Stop

Reuse the **same** ActiveText status UI/state as Home — do not create a second independent ActiveText state.

Do not redesign Speak into final polished consumer UI during M1 unless required for the playback contract.
