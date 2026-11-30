# BUILD_FROM_ZERO.md

**Project:** SeeLess AI Speech  
**Baseline:** `0.9.12-FreePlan-Stable-Release-OK` · versionCode **40**  
**Package:** `com.seeless.ai.speech`

---

## 1. Required environment

- macOS / Linux with Android Studio (recent stable) recommended  
- JDK **17**  
- Android SDK: **compileSdk 35**, **minSdk 26**, targetSdk **35**  
- Device with system TTS (Google TTS and/or OEM engines)  
- Real device preferred for overlay + clipboard (Xiaomi HyperOS is primary test target)

---

## 2. Project root structure

```
SeeLess-AI-Speech/
├── AGENTS.md
├── AI_CONTEXT.md
├── README.md
├── BUILD_FROM_ZERO.md
├── BUILD_STATUS.md
├── android/          ← open this in Android Studio
├── docs/
├── tools/
```

Open **`android/`** as the Gradle project root.

---

## 3. Build

```bash
cd android
chmod +x gradlew
./gradlew :app:assembleDebug
```

APK path (when successful):

```text
android/app/build/outputs/apk/debug/app-debug.apk
```

Only terminal **`BUILD SUCCESSFUL`** counts as APK_BUILD PASS.

---

## 4. Gates

| Gate | Meaning |
|------|---------|
| SOURCE | Tree/docs consistency |
| PREBUILD | Optional early compile when env allows |
| APK_BUILD | Real assembleDebug SUCCESS |
| DEVICE_TEST | Real-device evidence |

`PREBUILD=ENV_UNAVAILABLE` is not a SOURCE failure. Do not invent PASS.

Current gate status: see `docs/PROJECT_STATE.md` and `BUILD_STATUS.md`.

---

## 5. Agent docs first

Before coding: `AGENTS.md` → `AI_CONTEXT.md` → `docs/PROJECT_STATE.md` → `docs/ARCHITECTURE.md` → `docs/STRUCTURE_MAP.md`.

If docs conflict with source, **source wins** — update docs after verification.
