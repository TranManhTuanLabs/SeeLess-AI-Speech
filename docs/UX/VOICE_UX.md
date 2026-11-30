# 🎙️ VOICE_UX.md

**Project:** SeeLess AI Speech  
**Version:** 0.2  
**Status:** LOCKED (2026-09-08)  
**Document Role:** Voice / engine status UX (not a manual provider picker)

---

## 1. Purpose

Show **current automatic TTS engine status** and diagnostics.  
Core speech must work without forcing the user to pick an engine.

---

## 2. Principles

- **Auto selection** by ProviderResolver ranking among usable engines
- VoiceScreen is **status / diagnostics**, not a provider marketplace
- Failures must state **why** (not discovered, init failed, no usable engine)
- Never show fake rows like “Android System TTS (unavailable)” for hard-coded IDs

---

## 3. Core UX

| Element | Role |
|---------|------|
| Current engine | Label + package of auto-selected engine |
| Status | Ready / Init failed / No usable engine |
| Available engines list | Read-only diagnostics from discovery |
| System settings link | Optional: open Android TTS settings |
| Download TTS Engines | Expandable install help links (Play Store / GitHub). Not provider selection. |

Canonical URLs: `docs/FEATURES/SPEECH_ENGINE.md` §3.1.

---

## 4. Explicit avoidances

- Manual preferred-engine picker as the primary path
- Hard-coded provider ID buttons
- Mixing AI model selection into Voice

---

## 5. Status

**LOCKED** v0.2

**Related:** FEATURES/SPEECH_ENGINE · CONTRACTS/SPEECH_PROVIDER · ARCHITECTURE
