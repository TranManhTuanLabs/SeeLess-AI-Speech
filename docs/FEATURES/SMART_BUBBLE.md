# FEATURES — Smart Bubble / Smart Sidebar (0.9.12)

**Status:** IMPLEMENTED (core)  
**Host:** `SmartSidebarOverlayManager`  
**Controller:** `SmartBubbleController`  
**Form factor:** Edge Smart Sidebar (not circular chat-head)

---

## Purpose

Contextual capture + playback affordance over other apps.

- Primary tap → Capture Clipboard Now → ActiveText → Speak from beginning  
- Long-press → Expand Features Menu  
- Playing/Paused → docked edge (**Active**)  
- Does not own PlaybackController or SpeechProvider

---

## Presentation states (`BubbleUiState`)

| Enum | Meaning |
|------|---------|
| Hidden | No overlay window |
| EdgeIdle | Ready edge tab (half-retract visual) |
| Active | Full edge tab while Playing/Paused (product Docked) |
| Expanded | Features menu |

### vs playback

`SpeechSessionState` is independent. Hidden UI does not stop audio.

**Invariant:** Playing or Paused ⇒ presentation Active (Docked).

---

## Touch → dock

```text
DOWN → optional MOVE (moved) → UP
  if !moved && !longPress → Capture tap
  longPress → menu
  after drag → snapToEdge
```

### snapToEdge (source)

- Size: `maximumWindowMetrics` / `getRealMetrics`
- Edge from center X
- halfRetract: shrink visual width (not negative X)
- Window width = visual + **HIT_PADDING_DP (28)**
- Pin x to 0 or screenW − width

**TAB_WIDTH_DP = 36**. Flags: `NOT_FOCUSABLE | LAYOUT_IN_SCREEN | NOT_TOUCH_MODAL`.  
**Never** reintroduce `FLAG_LAYOUT_NO_LIMITS`.

### Rotation

Configuration change → preferred edge → snapToEdge.

---

## Expand menu (locked order)

1. Capture Clipboard Now — IMPLEMENTED  
2. STOP — IMPLEMENTED  
3. Replay — IMPLEMENTED  
4. Translate + Speak — PLACEHOLDER (`SHOW_INCOMPLETE_AI_MENU`)  
5. Summarize + Speak — PLACEHOLDER  
6. Hide sidebar — IMPLEMENTED  
7. Open AI Speech — IMPLEMENTED  

Hide by flag; do not delete slots or reorder.

---

## Timeout

8-minute Idle/Ready policy exists; **`ENABLED = false`** at 0.9.12.

---

## Appearance

Presets Blue | Purple | Pearl | Dark. Opacity + optional auto-rotate.  
`DEV_VISUAL_TRIAL_ENABLED = false`.

---

## Forbidden

Chat-head primary UX · tap = Pause/Resume · overlay owns TTS · negative-X retract needing NO_LIMITS · feature ON ⇒ always visible
