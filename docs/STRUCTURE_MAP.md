# STRUCTURE_MAP.md

**Baseline:** 0.9.12-FreePlan-Stable-Release-OK · versionCode 40  
**Rule:** This map mirrors the **actual product tree**. Canonical narrative tree also lives in `AI_CONTEXT.md` → Project Documentation Map. Keep both aligned after any add/remove.

---

## Product root (`/home/workdir/artifacts`)

```text
AGENTS.md
AI_CONTEXT.md
BUILD.md
BUILD_FROM_ZERO.md
BUILD_STATUS.md
README.md
assets/icon/                # VISUAL MASTER (immutable) — not Android runtime
  SeelessAI-ICON-base-1024.png  # primary visual master 1024×1024
  SeelessAI-ICON-base-512.png   # approved 512 master / Play candidate
marketing/play-store/icon/
  play-store-icon.png           # Play Store distribution (= approved 512; not adaptive FG)
android/                    # Gradle multi-module app
docs/                       # Engineering documentation (start: AGENT_HANDOFF.md)
.github/workflows/          # CI: test.yml, build.yml, release.yml (see docs/GIT-CI-BUILD-SETUP.md)
tools/                      # Build/env helpers
SMART_BUBBLE_REGRESSION_INVESTIGATION/   # ISOLATED — not product source
```

---

## Android modules (`android/`)

| Module | Package root | Role |
|--------|--------------|------|
| `:app` | `com.seeless.ai.speech` | Application, UI, wiring, ClipboardCaptureActivity, entitlement DEV |
| `:core` | `…core` | Domain: ActiveText, LatestClipboardSnapshot, session state, commands |
| `:common` | `…common` | Shared utilities |
| `:capture` | `…capture` | TextCaptureEngine, ClipboardSessionMonitor, normalizer |
| `:overlay` | `…overlay` | SmartSidebarOverlayManager, SmartBubbleController, appearance |
| `:playback` | `…playback` | PlaybackController, MediaSession, FGS |
| `:providers-api` | `…providersapi` | SpeechProvider interface, ProviderResolver |
| `:providers-android` | `…providersandroid` | Android TTS engines, TtsTextChunker |
| `:providers-local` | `…providerslocal` | Local offline stub provider |
| `:providers-cloud` | `…providerscloud` | Cloud TTS stub / future |
| `:reader` | `…reader` | Pure RSVP engine: `RsvpEngine`, `TokenIndexMap`, `WordPlayer`, `ReaderViewModel`, `ReaderSettingsStore` (no Android UI) |
| `:ai` | `…ai` | Optional AI text actions (not required for speech) |

**Gradle:** `android/settings.gradle.kts` includes all modules above. Wrapper: `android/gradlew`.

---

## Key runtime classes (source of truth)

| Concern | Primary types |
|---------|----------------|
| App wiring | `SeeLessApp`, `MainActivity`, `SeeLessAppRoot` |
| Active text | `ActiveText`, `ActiveTextHolder` / `InMemoryActiveTextHolder` |
| Clipboard cache | `LatestClipboardSnapshot` |
| Capture | `TextCaptureEngine`, `ClipboardSessionMonitor`, `ClipboardTextCapture`, `IntentTextCapture` |
| Focused capture | `ClipboardCaptureActivity`, `TextCaptureEntryActivity` |
| Bubble UI host | `SmartSidebarOverlayManager` (implements `BubbleOverlayHost`) |
| Bubble logic | `SmartBubbleController`, `BubbleAffordanceMapper`, `BubbleUiState` |
| Playback | `PlaybackController`, `PlaybackForegroundService`, `PlaybackMediaSession` |
| Reader (RSVP) | `RsvpEngine`, `TokenIndexMap`, `WordPlayer`, `ReaderViewModel`, `ReaderSettingsStore`; UI: `ReadScreen`, `ReaderContent`, `ReaderSettingsPanel`, `LiteReaderPanel`, `LiteReaderOverlayManager` |
| TTS | `AndroidTtsSpeechProvider`, `AndroidTtsEngineDiscovery`, `TtsTextChunker`, `ProviderResolver` |
| Prefs | `AppFeaturePreferences` |
| Entitlement (DEV) | `EntitlementResolver`, `DevTestEntitlementSource`, `EntitlementPlan` |
| Theme | `ui/theme/Theme.kt` |

---

## Documentation tree (`docs/`)

```text
docs/
├── PROJECT_STATE.md          # Current checkpoint (must stay current)
├── MASTER_PLAN.md
├── TASK_QUEUE.md
├── CHANGELOG.md
├── ARCHITECTURE.md           # Canonical architecture SOT (source-aligned)
├── DECISIONS.md              # Locked decisions + reasons
├── TROUBLESHOOTING.md        # Hard-bug lessons only
├── ARCHITECTURE-old-chatGPT-initial.md  # Long-form narrative (same 0.9.12 truth)
├── STRUCTURE_MAP.md          # This file
├── UI_DESIGN.md
├── SMART_BUBBLE_EVOLUTION.md # Historical docking/flash engineering
├── PLAY_STORE_READINESS.md
├── RELEASE_CHECKLIST.md
├── PRIVACY.md
├── CLOUD_TTS_ARCHITECTURE.md # Future only
├── DESIGN_SYSTEM/
├── UX/
├── FEATURES/
│   ├── SMART_BUBBLE.md
│   ├── SMART_SIDEBAR.md
│   ├── TEXT_CAPTURE.md
│   ├── SPEECH_ENGINE.md
│   ├── SPEECH_PLAYER.md
│   ├── SETTINGS.md
│   ├── FAST_READ.md
│   └── READER_SPEC.md      # Reader button/flows/speaker/style spec (Lite + Full)
├── CONTRACTS/
├── STATE_MACHINE/
│   ├── SMART_BUBBLE_STATE.md
│   └── SPEECH_SESSION_STATE.md
├── RESEARCH/
└── ADR/                      # Signpost only — decisions live in DECISIONS.md
```

Root agent entry: `AGENTS.md` → `AI_CONTEXT.md` → `docs/PROJECT_STATE.md` → `docs/ARCHITECTURE.md` → this map → feature docs.

---

## Explicit non-product

- `SMART_BUBBLE_REGRESSION_INVESTIGATION/` — investigation snapshots only; never merge into product tree by accident.
- `android/**/build/`, `.gradle/` — generated; not source of truth.


## App launcher icon layers (v5 frozen / v6 docs)

Three **different** layers — do not treat all PNGs as masters:

| Layer | Path | Meaning |
|-------|------|---------|
| **Visual Master** | `assets/icon/SeelessAI-ICON-base-{1024,512}.png` | Immutable approved artwork |
| **Play Store** | `marketing/play-store/icon/play-store-icon.png` | Listing asset (= 512 master) |
| **Android runtime** | `android/app/src/main/res/mipmap-*` | Launcher resources only |

```text
android/app/src/main/res/
├── mipmap-anydpi-v26/          ← Adaptive composition (API 26+)
│   ├── ic_launcher.xml         # bg + fg
│   └── ic_launcher_round.xml
├── mipmap-{mdpi…xxxhdpi}/
│   ├── ic_launcher.png         # LEGACY/FALLBACK = FULL master densities
│   ├── ic_launcher_round.png   # LEGACY/FALLBACK = FULL master
│   └── ic_launcher_foreground.png  # ADAPTIVE FG = DERIVED inset (not master)
└── values/colors.xml           # ic_launcher_background = #7024C7
```

- **Adaptive FG (v5):** derived from 1024 master, content ≈ 66/108 of canvas, centered, transparent pad — Xiaomi device-tested.
- **Legacy:** full master; never replace with inset FG.
- **Manifest:** `android:icon` / `roundIcon` → `@mipmap/ic_launcher` / `@mipmap/ic_launcher_round`.
- **SOT procedure:** `docs/DESIGN_SYSTEM/ICON_GUIDELINE.md` (launcher section).
- **v4 trap:** full-bleed master as adaptive FG → OEM zoom/crop/double-mask. **Do not repeat.**

