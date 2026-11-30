# CONTRACTS/TEXT_CAPTURE.md

**Project:** SeeLess AI Speech  
**Version:** 0.3  
**Status:** LOCKED (evidence alignment)  
**Last Updated:** 2026-09-11  
**Document Role:** Text capture technical contract

---

## 1. Purpose

Define capture interface expectations and platform constraints without prescribing a single OEM workaround.

---

## 2. Responsibilities

- Normalize text (TextNormalizer)  
- Reject empty / unusable text  
- Produce CaptureResult → ActiveText when committed  
- Support multiple sources (Clipboard, Share, ProcessText, …)  

Non-responsibilities: choosing TTS, rendering Bubble, AutoSpeak policy (product layer).

---

## 3. Platform clipboard constraints

**AOSP:** `getPrimaryClip()` often returns null when the app is not focused / not default IME.

**Xiaomi runtime evidence (v0.8.0 / 19):**

| Attempt | Typical result |
|---------|----------------|
| Event-driven `OnPrimaryClipChangedListener` (`focusedGesture=false`) | Often `CLIP_READ_SUCCESS` |
| Overlay-triggered manual read (`focusedGesture=true`) while another app focused | Often `CLIP_READ_BLOCKED` / empty |

**Do not document** “overlay `getPrimaryClip` always works.”

**Do not claim** the event path universally bypasses restrictions on all OEMs.

---

## 4. Latest clipboard snapshot (M1 direction)

Investigational model:

- ClipboardChanged **may** refresh a latest-clipboard snapshot/cache.  
- Smart Bubble “Capture Clipboard Now” should request the **latest available** clipboard content (snapshot and/or direct read).  
- Promoting snapshot → ActiveText → Speak happens only on **explicit** M1 triggers (Bubble tap, Share, ProcessText).  

Not yet a locked implementation algorithm. No FGS / Accessibility / polling mandated at documentation stage.

---

## 5. Logging expectations

Instrument:

```
capture request
→ clipboard access attempt (focusedGesture true/false)
→ getPrimaryClip result
→ extracted text or BLOCKED/EMPTY
→ ActiveText update (if any)
→ speech trigger (if any)
```

Distinguish failure stages; do not hide clipboard-access failure by inventing ActiveText.

---

## 6. Related

FEATURES/TEXT_CAPTURE.md · FEATURES/SMART_BUBBLE.md · ARCHITECTURE.md
