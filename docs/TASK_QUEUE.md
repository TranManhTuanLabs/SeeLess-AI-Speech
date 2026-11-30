# TASK_QUEUE.md

**Updated:** 2026-11-29  
**Baseline:** `0.9.12-FreePlan-Stable-Release-OK` · versionCode **40**  
**Checkpoint:** `0.9.12-FreePlan-Stable-Release-OK-Icon2-v1`

Executable work only. Status of product reality → `PROJECT_STATE.md`. History → `CHANGELOG.md`.

---

## Done (selected recent)

| ID | Item |
|----|------|
| M1 | Focused clipboard capture (0.8.4) — Xiaomi PASS historically |
| M2-SIMPLE | AutoSpeak best-effort path (same focused pipeline) |
| 0.9.12 | Free Plan stable source baseline + UI freeze policy |
| HomeUX-v1…v8 | PureDark themes, Home/Settings/Voices polish, Custom BG DEV UI |
| Icon2-v1 | Launcher artwork ICON2 + adaptive v5 construction |
| DOCS-HANDOFF | Agent handoff doc normalization (this pass) |

---

## Open — release path (priority)

| ID | Task | Notes |
|----|------|--------|
| CI-WORKFLOWS | Push source baseline + `.github/workflows/` (test / build / release) + `docs/GIT-CI-BUILD-SETUP.md` to empty repo; first Tests + Build runs green, debug APK artifact downloadable | Pushed 2026-12-01 (commits `69daaa98` + binaries + `8c7fa89`). CI fix rounds since: setup-android `tools` package (`02854b5`), gradlew exec bit (`f69f633`), TextNormalizerTest compile error (`3dd2969`), IdleReadyTimeout M1-lock test (`cad4df6`), playback Completed fix (`89d1297`). Tests #6 + Build #6 green (`SeeLess-Android-6`) — main green. Next: remove IdleReadyTimeout timer + fix drag-release tuck (run #7). See `docs/GIT-CI-BUILD-SETUP.md` §5–§6. |
| MAC-912 | `cd android && ./gradlew :app:assembleDebug` on **current** tree | APK_BUILD evidence only on Mac |
| DEVICE-912 | Xiaomi regression full 0.9.12 (capture, Sidebar, themes, icon, TTS) | DEVICE_TEST only with device logs |
| PLAY-PRIVACY | Public Privacy Policy HTTPS URL | Blocker for store |
| PLAY-LISTING | Store listing assets + short/full description EN (± VI) | See PLAY_STORE_READINESS |
| PLAY-SIGN | Play App Signing + AAB/release build | After APK_BUILD confidence |
| PLAY-DATA | Data safety + permissions justifications | Align with PRIVACY.md |

---

## Open — product (PO decision required before work)

| ID | Task | Notes |
|----|------|--------|
| R-BUBBLE-SIDEBAR | Research Bubble ↔ Sidebar gesture switch | **Not** approved for implementation |
| FEAT-TRANSLATE | Translate + Speak | Menu slot may exist; feature incomplete |
| FEAT-SUMMARIZE | Summarize + Speak | Same |
| FEAT-CLOUD-TTS | Cloud TTS production | Docs only in CLOUD_TTS_ARCHITECTURE |
| FEAT-BILLING | Google Play Billing | Plan UI + DEV entitlement only today |

---

## Explicitly closed / do not reopen

- Guaranteed background clipboard interception / clipboard daemon / polling  
- Accessibility-as-clipboard-reader for AutoSpeak  
- History / Saved Text library as core product  
- Cosmetic UI redesign loops (post-0.9.12 freeze)  
- Treating Sandbox as Android build server (PREBUILD = ENV_UNAVAILABLE is acceptable)

---

## Agent rule

Only one implementation agent at a time. Pick **one** Open row, implement or document, checkpoint, then stop for Human review when scope is release-sensitive.
