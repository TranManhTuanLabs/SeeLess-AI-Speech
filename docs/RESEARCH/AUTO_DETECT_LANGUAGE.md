# AUTO_DETECT_LANGUAGE.md

**Status:** Research only — **no production code** for mixed-language segmentation yet.  
**Context:** Voices tab “Auto-detect” is a language **preference**, not a segmenter.

## Problem

Mixed text example: `Xin chào everyone, today I want to...`

Desired future:

```
Text → Language detector → Segment by language → Voice per segment → Speech queue
```

## Options

| Option | Accuracy | Offline | Privacy | Battery | Integration |
|--------|----------|---------|---------|---------|-------------|
| **A. Android / simple heuristics** (script detection, limited APIs) | Low–medium for mixed | Yes | On-device | Low | Pre-`SpeakOptions` |
| **B. ML Kit Language Identification** | Good for whole-string lang id; weaker for fine segments | Model on-device | On-device | Medium (model load) | Before PlaybackController.play |
| **C. TTS provider multi-lang / SSML** | Depends on engine | Usually yes for system TTS | On-device | Low | Inside `SpeechProvider` |

## Recommendation (provisional)

1. Short term: keep Auto-detect = “do not force languageTag; let engine default”.
2. Medium: optional **ML Kit** whole-utterance language → pick VI vs EN voice; still one voice per utterance.
3. Long: true **segment queue** only if product requires bilingual paragraph reading quality.

Do not implement until product prioritizes bilingual segmentation over other 1.0 gates.
