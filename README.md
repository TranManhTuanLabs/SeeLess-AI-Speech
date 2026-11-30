# SeeLess AI Speech

**Play Store name:** SeeLess AI Speech: Text to Speech  
**Package:** `com.seeless.ai.speech`  
**Current baseline:** `0.9.12-FreePlan-Stable-Release-OK` · versionCode **40**  
**Role:** Stable **product source** baseline (not Google Play published)

Turn any text into voice. Listen anywhere with AI Smart Bubble.

## Agent entry path

1. `AGENTS.md` — operating rules  
2. `AI_CONTEXT.md` — product contract  
3. `docs/PROJECT_STATE.md` — current checkpoint & gates  
4. `docs/ARCHITECTURE.md` — system architecture from source  
5. `docs/STRUCTURE_MAP.md` — tree index  
6. Relevant `docs/FEATURES/*` and `docs/STATE_MACHINE/*`  
7. **Inspect source** before changing architecture  

**Conflict rule:** source is runtime truth; update docs when they disagree.

## Structure

```
SeeLess-AI-Speech/
├── AGENTS.md
├── AI_CONTEXT.md
├── README.md
├── BUILD.md / BUILD_FROM_ZERO.md / BUILD_STATUS.md
├── android/            # Gradle multi-module app
├── docs/               # Engineering documentation
├── tools/
```

## Core pipeline (0.9.12)

```
Capture (focused clipboard / Share / ProcessText)
  → LatestClipboardSnapshot (observation) / ActiveText (session)
  → Smart Sidebar (edge Bubble)
  → PlaybackController
  → Android TTS SpeechProvider (+ chunker)
  → Audio / MediaSession
```

AutoSpeak is **best-effort** only. Primary Bubble tap = Capture + Speak (not Pause/Resume).

## Gates

| Gate | Meaning |
|------|---------|
| SOURCE | Source/docs consistency |
| PREBUILD | Early build when env allows |
| APK_BUILD | Real `./gradlew :app:assembleDebug` SUCCESS |
| DEVICE_TEST | Device evidence (e.g. Xiaomi) |

See `docs/PROJECT_STATE.md` and `BUILD_STATUS.md` for current statuses — do not invent PASS.

## Quick start

See [BUILD_FROM_ZERO.md](BUILD_FROM_ZERO.md).

## License / ownership

Private project — SeeLess AI Speech.
