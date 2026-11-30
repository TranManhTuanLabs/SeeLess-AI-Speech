# 🔊 FEATURES/SPEECH_ENGINE.md

**Project:** SeeLess AI Speech  
**Version:** 0.2  
**Status:** LOCKED (architecture clarification 2026-09-08)  
**Last Updated:** 2026-09-08  
**Document Role:** Feature view of speech engines / providers

---

## 1. Purpose

Describe speech synthesis using the SpeechProvider model and **real Android TTS engine discovery**.

---

## 2. Principles

- Provider-first architecture
- **Source of truth for engines:** Android platform discovery (`TextToSpeech.getEngines()`), not a hard-coded package list
- Known packages (Google / Hayai / Sherpa) are for **ranking and diagnostics only**
- Baseline: any usable system / discovered Android TTS engine
- **AI Provider is separate** and returns text only

---

## 3. Android TTS discovery (normative)

```
TextToSpeech.getEngines()          → EngineInfo { name=package, label, icon }
+ queryIntentServices(TTS_SERVICE) → cross-check
+ <queries> TTS_SERVICE in manifest (Android 11+)
```

**Not sufficient for “available”:**

- PackageManager says package installed

**Required for “usable”:**

1. Engine discovered by platform
2. `TextToSpeech(context, listener, enginePackage)` OnInit **SUCCESS**
3. Optional: voice/locale usable for product languages
4. Preferred: short speak path succeeds when validating

States:

| State | Meaning |
|-------|---------|
| NOT_DISCOVERED | Platform did not list engine |
| DISCOVERED | Listed by getEngines / TTS_SERVICE |
| INIT_FAILED | Constructed but OnInit ERROR |
| USABLE | OnInit SUCCESS (and optional speak probe) |
| NO_USABLE_ENGINE | No engine passed usability |

---

## 3.1 Minimum runtime — Google TTS

SeeLess needs at least one usable TTS engine to speak.

- **Identity (detection):** package `com.google.android.tts` via PackageManager / `AndroidTtsEngineDiscovery.isGoogleTtsInstalled` — **not** localized app label.
- **Home:** if package missing → show install panel (same visual language as Enable Smart Bubble); if installed → hide panel. Re-check on `ON_RESUME`.
- Installed ≠ selected engine: panel stays hidden when Google TTS is present even if another engine is selected.
- Play Store: https://play.google.com/store/apps/details?id=com.google.android.tts

Also required for full UX: Smart Bubble overlay permission (separate panel).

## 3.2 Official download links (Voices help surface)

Shown under **Voices → TTS Provider → Download Text-To-Speech Provider**.  
Help/install links only — **not** a second provider registry and does not change discovery/selection.

| Identity / fallback title | Source | URL |
|---------------------------|--------|-----|
| `com.google.android.tts` — display name from PackageManager when installed (**Recommended**) | Play Store | https://play.google.com/store/apps/details?id=com.google.android.tts |
| HayaiTTS | GitHub | https://github.com/HayaiApp/HayaiTTS |
| NekoSpeak | GitHub | https://github.com/siva-sub/nekospeak |
| Next-gen Kaldi: TTS | GitHub | https://github.com/jing332/SherpaOnnxTtsEngineAndroid |
| sherpa-onnx | GitHub | https://github.com/k2-fsa/sherpa-onnx |

**Display name rule:** for installed Play Store packages, UI uses `PackageManager` application label (locale-aware). Do not hard-code English “Google Text-to-Speech” as the sole identity check.

**sherpa-onnx** is **Dev only · self-build APK** — not presented as a normal end-user recommendation.

## 4. Auto selection (normative)

User does **not** manually pick a TTS engine for core speech.

Ranking among **USABLE** engines only:

1. `com.google.android.tts`
2. `dev.ahmedmohamed.hayaitts`
3. `com.k2fsa.sherpa.onnx.tts.engine`
4. Default / other system engines
5. Remaining discovered usable engines

If ranked engine fails init → skip to next.  
If none usable → `NO_USABLE_ENGINE` and clear UI reason.

---

## 5. Explicit separation

```
AI Provider        → text transformation
SpeechProvider     → voice synthesis (bound to one engine package when Android TTS)
PlaybackController → playback orchestration
ProviderResolver   → discover + rank + select usable provider
```

---

## 6. Status

**LOCKED** (v0.2 discovery / auto-select clarification)

**Related:** CONTRACTS/SPEECH_PROVIDER · VOICE_UX · ARCHITECTURE · SPEECH_PLAYER
