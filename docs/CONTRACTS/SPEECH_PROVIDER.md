# 📜 CONTRACTS/SPEECH_PROVIDER.md

**Project:** SeeLess AI Speech  
**Version:** 0.1  
**Status:** LOCKED
**Last Updated:** 2026-09-07  
**Document Role:** SpeechProvider abstraction contract

---

## 1. Purpose

Define the provider-first speech synthesis boundary.

**SpeechProvider = Voice Synthesis only.**  
It is not an AI abstraction.

---

## 2. Conceptual Operations

- Initialize / shutdown (lifecycle)
- Speak(text, options)
- Stop
- List voices / languages where available
- Report capabilities
- Report availability
- Report errors

---

## 3. Inputs / Outputs

**Input:** text (+ rate/voice/language options as supported)  
**Output:** audio synthesis driven through the playback path; status events (start, done, error)

Exact streaming vs file vs callback style is implementation detail within architecture bounds.

---

## 4. Capabilities Model

Providers expose capabilities such as:

- Supported languages
- Voice list
- Rate control
- Offline/online requirement
- Bilingual behavior quality hints (optional)

Resolver/fallback uses capabilities; UI should not embed provider-specific branching.

---

## 5. Baseline

Android System TTS is the baseline provider for MVP speech.

---

## 6. Non-Responsibilities

- Playback queue ownership (PlaybackController)
- MediaSession ownership
- AI text transformation
- Smart Bubble UI

---

## 7. Status

**LOCKED**

**Related:** FEATURES/SPEECH_ENGINE · PLAYBACK_CONTROLLER · ARCHITECTURE


---

## Android TTS engine binding (2026-09-08)

For `providers-android`:

- One `SpeechProvider` instance may bind to **one** `enginePackage`.
- Construction: `TextToSpeech(context, onInit, enginePackage)`.
- Do not use deprecated `setEngineByPackageName`.
- `isAvailable()` must reflect **OnInit SUCCESS**, not package install alone.
- Resolver selects among usable providers automatically (see FEATURES/SPEECH_ENGINE.md).
