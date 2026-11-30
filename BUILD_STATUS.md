# BUILD_STATUS.md

**Product:** SeeLess AI Speech  
**versionName:** `0.9.12-FreePlan-Stable-Release-OK`  
**versionCode:** `40`  
**Documentation / source checkpoint:** `0.9.12-FreePlan-Stable-Release-OK-Icon2-v1`  
**Updated:** 2026-11-29

---

## Gates (never merge these columns)

| Gate | Status | Evidence rule |
|------|--------|----------------|
| SOURCE | **PASS** | Static tree + docs handoff alignment |
| PREBUILD | **ENV_UNAVAILABLE** | Constrained Sandbox — do not loop on SDK install |
| APK_BUILD | **NOT_RUN** | Requires Mac: command below on **this** tree |
| DEVICE_TEST | **NOT_STARTED** | Requires Xiaomi (or equivalent) on APK from this tree |

Partial historical passes (e.g. M1 0.8.4, icon adaptive v5 on an earlier APK) **do not** set DEVICE_TEST = PASS for 0.9.12 Icon2-v1.

---

## Mac build command

```bash
cd android
chmod +x gradlew
./gradlew :app:assembleDebug
```

Only terminal output **BUILD SUCCESSFUL** → APK_BUILD **PASS**.  
APK path (typical): `android/app/build/outputs/apk/debug/`.

---

## Related docs

- Reality: `docs/PROJECT_STATE.md`  
- Queue: `docs/TASK_QUEUE.md`  
- Handoff: `docs/AGENT_HANDOFF.md`  
- Store: `docs/PLAY_STORE_READINESS.md`
