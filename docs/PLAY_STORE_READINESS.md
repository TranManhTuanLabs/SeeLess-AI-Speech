# PLAY_STORE_READINESS.md

**Status:** Checklist for release preparation — **not** published.  
**Aligned product baseline:** `0.9.12-FreePlan-Stable-Release-OK` · versionCode **40**  
**Updated:** 2026-11-29

No Play Console / release-signing config is assumed complete in source until Human confirms.

---

## App identity

| Field | Value |
|-------|--------|
| Project | SeeLess AI Speech |
| Play Store name | SeeLess AI Speech: Text to Speech |
| Package / applicationId | `com.seeless.ai.speech` |
| Short description | Turn any text into voice. Listen anywhere with AI Smart Bubble. |
| versionName | `0.9.12-FreePlan-Stable-Release-OK` (release naming may change at store cut) |
| versionCode | `40` (must increase for each Play upload) |
| Channels | local/Xiaomi → closed testing → production |

---

## Required checklist

- [ ] Google Play Developer account  
- [ ] App signing (Play App Signing recommended)  
- [ ] Privacy Policy URL (public HTTPS)  
- [ ] Data safety form  
- [ ] Permissions declaration with in-app justifications  
- [ ] Content rating questionnaire  
- [ ] Target / compile SDK acceptable to current Play policy  
- [ ] Store listing (EN + optional VI): screenshots, feature graphic, short/full description  
- [ ] Launcher / feature graphic consistent with **ICON2** masters (`assets/icon/`, Play 512)  
- [ ] Account / data deletion policy if accounts appear later (N/A for current Free core)  
- [ ] Mac release/AAB build PASS  
- [ ] Device regression PASS on target OEM (Xiaomi primary)

---

## Permissions & behavior (listing / data safety draft)

| Topic | Positioning |
|-------|-------------|
| **Overlay** | Required for Smart Bubble/Sidebar over other apps for **explicit** capture/speak. User grants “display over other apps”. |
| **Clipboard** | Read on **explicit** user action (Bubble / menu / Share / ProcessText) or **best-effort** AutoSpeak when the OS delivers change events. **No** continuous monitoring for storage. |
| **TTS** | On-device Android TTS by default. |
| **Accessibility** | **Not** used for capture. Do not claim Accessibility-powered reading. |
| **Background** | No clipboard daemon. Playback may continue via MediaSession/FGS; FGS is for media, not silent clipboard scraping. |
| **Network** | Not required for core local TTS. Future cloud voices need explicit enablement + user key. |

---

## Privacy positioning (canonical)

- No continuous clipboard monitoring for storage.  
- Speech **on-device by default**.  
- Cloud voice **optional / future**.  
- No History library as a product feature in current Free core.  
- No Accessibility abuse or hidden collection.

## AutoSpeak (store-safe wording)

AutoSpeak is **best-effort**:

- If Android exposes a clipboard-change event → focused capture path may run → Speak.  
- If the OS does not expose the event → **no automatic action**.  
- No polling, no OEM clipboard bypass, no Accessibility workaround for AutoSpeak.

---

## Engineering gates before store upload

1. `APK_BUILD` PASS (Mac) on current tree  
2. `DEVICE_TEST` PASS (Xiaomi regression)  
3. Privacy Policy URL live  
4. Listing + data safety consistent with this document and `docs/PRIVACY.md`
