# FEATURES/SMART_SIDEBAR.md

**Project:** SeeLess AI Speech  
**Version:** 0.1  
**Status:** LOCKED (Phase 7.10)  
**Last Updated:** 2026-09-08  

---

## 1. Purpose

Smart Sidebar is the edge presentation of **Smart Bubble**, a **core product feature** and primary contextual interaction mechanism.

It is the **only** overlay control surface implementation for SeeLess.  
It follows Xiaomi HyperOS **Quick Ball interaction model** (edge dock, half-hide, expand on demand) without cloning proprietary pixels.

Not a chat-head. Not a permanent assistant.

---

## 2. State machine

```
Hidden / EdgeIdle (M1 may keep surface available for capture)
  │  primary tap = Capture Clipboard Now → ActiveText → Speak
  ▼
Active (Playing / Paused)  ← Docked immediately when Playing starts
  │  primary tap still = Capture Clipboard Now → Speak (not Pause)
  │  long-press → Expanded (Replay, Capture Clipboard Now, placeholders)
  ▼
Idle/Ready docked or EdgeIdle
```

Primary tap is **never** Pause/Resume. Playback controls are separate.
ClipboardChanged may cache latest text in M1 but must not auto-Speak.


---

## 3. UX behavior

| State | Visual | Interaction |
|-------|--------|-------------|
| Hidden | No WindowManager view | — |
| EdgeIdle | 22×120 dp vertical tab, half-retracted | Tap → Expanded; drag → snap edge |
| Expanded | Popup actions on edge anchor | Play/Replay, Close, More |
| Active | Full on-edge tab, play/pause glyph | Tap pause/resume |

- Outer edge flush to screen; only **inner** corners rounded  
- Persist left/right by last snap  
- Minimal obstruction  

---

## 4. Event chain (must hold on device)

```
Clipboard / Share / Manual
        ↓
ActiveTextHolder.set()  → changes StateFlow
        ↓
SmartBubbleController  ACTIVE_TEXT_RECEIVED
        ↓
map → EdgeIdle
        ↓
SmartSidebarOverlayManager SHOW_EDGE_IDLE
```

Playback state changes similarly refresh → Active / EdgeIdle / Hidden.

---

## 5. Android 16 notes

- Overlay requires `SYSTEM_ALERT_WINDOW`  
- Clipboard content still requires input focus to *read*; sidebar only reacts after ActiveText exists  
- Process death removes listener; `ensureClipboardMonitoring()` on resume re-registers  

---

## 6. Implementation

| Class | Role |
|-------|------|
| `SmartSidebarOverlayManager` | WindowManager surface (only overlay) |
| `SmartBubbleController` | State mapping + commands |
| `ActiveTextHolder.changes` | Reactive ActiveText stream |

Legacy `BubbleOverlayManager` is not used by `SeeLessApp`.

---

## 7. Runtime log checklist

```
SeeLessSidebar: ACTIVE_TEXT_RECEIVED …
SeeLessSidebar: STATE_CHANGE Hidden->EdgeIdle
SeeLessSidebar: SHOW_EDGE_IDLE …
SeeLessSidebar: STATE_CHANGE EdgeIdle->Expanded
```

---

## 8. Two positions (concept — future, not implemented)

1. **Edge sidebar (current):** the bubble lives docked at the screen edge
   (half-peek, `EdgeIdle`); 3s after the last touch it auto-tucks back to
   the half-peek (tuck, not hide). Closing the expand menu also schedules
   the 3s tuck.
2. **Free bubble (future):** if the user drags the bubble off the sidebar
   it becomes a free bubble (no longer tucks to the edge); dragging it back
   to the edge tucks it into the sidebar again. Concept only — no code.

Detail: `docs/FEATURES/SMART_BUBBLE.md` (Timeout + Two positions) ·
`docs/ARCHITECTURE.md` §12.5 (same content in
`docs/ARCHITECTURE-old-chatGPT-initial.md` §12).

