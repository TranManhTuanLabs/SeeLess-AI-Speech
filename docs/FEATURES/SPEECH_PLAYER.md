# ▶️ FEATURES/SPEECH_PLAYER.md

**Project:** SeeLess AI Speech  
**Version:** 0.1  
**Status:** LOCKED
**Last Updated:** 2026-09-07  
**Document Role:** Playback behavior feature specification

---

## 1. Purpose

Define play / pause / resume / replay / stop (if exposed), speech session behavior, foreground playback, MediaSession, and lifecycle notes.

Technical boundary: `CONTRACTS/PLAYBACK_CONTROLLER.md`  
Session states: `STATE_MACHINE/SPEECH_SESSION_STATE.md`

---

## 2. Playback Responsibilities (Feature Level)

- Start speech for current session text
- Pause / Resume
- Replay while ActiveText remains available
- Stop when required
- Report completion and errors
- Integrate with system media surfaces via MediaSession where applicable
- Continue playback independent of Smart Bubble visibility

---

## 3. Independence from Bubble

Hiding or docking the Bubble must not by itself terminate playback.

Bubble is a control surface, not the playback engine.

---

## 4. System Media

Prefer standard Android media infrastructure:

- Foreground service when required by platform rules
- MediaSession
- MediaStyle notification / system controls
- OEM Dynamic Island-style presentation is optional and device-dependent

---

## 5. Errors

- Surface failures clearly
- Allow retry when sensible
- Do not leave UI claiming “Playing” when audio has failed

---

## 6. Status

**LOCKED**

**Related:** PLAYBACK_CONTROLLER contract · SPEECH_SESSION_STATE · SMART_BUBBLE · ARCHITECTURE
