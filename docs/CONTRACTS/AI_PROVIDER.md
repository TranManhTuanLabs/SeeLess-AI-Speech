# 📜 CONTRACTS/AI_PROVIDER.md

**Project:** SeeLess AI Speech  
**Version:** 0.1  
**Status:** LOCKED
**Last Updated:** 2026-09-07  
**Document Role:** AI Provider contract (optional text intelligence)

---

## 1. Locked Separation

```
AI Provider        = Text intelligence (returns text)
SpeechProvider     = Voice synthesis
PlaybackController = Playback orchestration
```

AI must **not** be required for core Capture → Speak.

---

## 2. Conceptual Operations

Examples:

- Translate(text, target)
- Summarize(text)
- Explain(text)
- Other approved text transforms

**Output:** text result only.

---

## 3. Downstream Path

```
ActiveText
  → AI Provider
  → result text
  → language processing as needed
  → SpeechProvider
  → PlaybackController
```

---

## 4. Configuration

- Provider selection
- API key
- Optional model override

Stored securely; not required for baseline speech.

---

## 5. Failure Behavior

AI failure must not break core speech. User should still be able to Speak original ActiveText when appropriate.

---

## 6. Status

**LOCKED**

**Related:** ARCHITECTURE · SETTINGS_UX · FEATURES menu actions · MASTER_PLAN Phase 4
