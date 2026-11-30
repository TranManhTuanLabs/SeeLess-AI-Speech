# FEATURES — Text Capture (0.9.12)

**Status:** IMPLEMENTED (M1 focused path + M2 best-effort AutoSpeak)  
**Modules:** `:capture`, `:app` (ClipboardCaptureActivity, TextCaptureEntryActivity), `:core`

---

## Capture sources

| Source | Status | Notes |
|--------|--------|-------|
| Explicit Bubble / Capture Clipboard Now | IMPLEMENTED | Focused `ClipboardCaptureActivity` |
| Share (`ACTION_SEND`) | IMPLEMENTED | Entry activity → ActiveText → Speak |
| ProcessText | IMPLEMENTED | Same |
| ClipboardChanged listener | IMPLEMENTED as **observation** | May update `LatestClipboardSnapshot`; not guaranteed background delivery |
| Accessibility selection capture | NOT IMPLEMENTED as clipboard reader | Service may exist for other probes — not capture SOT |
| Polling | NOT IMPLEMENTED | By design |

---

## LatestClipboardSnapshot vs ActiveText

```text
ClipboardChanged (if any)
        ↓
  optional read → LatestClipboardSnapshot   // cache only
        ↓
  AutoSpeak OFF → stop (no ActiveText, no Speak)
  AutoSpeak ON  → focused capture Activity (best-effort)
        ↓
  ActiveText → PlaybackController → TTS
```

Explicit capture:

```text
Tap Bubble / menu Capture
        ↓
ClipboardCaptureActivity (focus)
        ↓
prefer snapshot.consume() else getPrimaryClip()
        ↓
ActiveText + Speak + finish()
```

---

## Platform constraint (canonical)

**ClipboardChanged ≠ guaranteed clipboard data access.**  
Focused app (or default IME) constraints apply. SeeLess uses short-lived focused Activity — not FGS-as-clipboard-hack, not polling, not OEM bypass.

AutoSpeak is **best-effort**: if OEM delivers no event, no automatic speech (not a product bug).

---

## Normalization

`TextNormalizer`: CRLF → LF, trim, collapse excessive blank lines. No language detection.

---

## Master Active gate

`AppFeaturePreferences.active` OFF → no new clipboard processing, no AutoSpeak, bubble gated, no new sessions.

---

## Forbidden documentation claims

- “Listener always reads clipboard in background”  
- “AutoSpeak guarantees cross-app capture”  
- History / Saved Text as capture storage
