# FEATURES — Smart Bubble / Smart Sidebar (0.9.12)

**Status:** IMPLEMENTED (core)  
**Host:** `SmartSidebarOverlayManager`  
**Controller:** `SmartBubbleController`  
**Form factor:** Edge Smart Sidebar (not circular chat-head)  
**Related:** `docs/FEATURES/SMART_SIDEBAR.md` · `docs/FEATURES/FAST_READ.md` (bubble mode + expand-menu Capture row) · `docs/STATE_MACHINE/SMART_BUBBLE_STATE.md` · `docs/ARCHITECTURE.md` §12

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

0. "Use Bubble For: Speak / Fast Read" — mode toggle, first row (shares the setting with Settings; the mode name is orange + underlined)  
1. "Speak From Clipboard" / "Read From Clipboard" — Capture row, always the OPPOSITE of the tap mode (Fast Read mode → Speak, Speak mode → Fast Read); label + action follow a mode toggle in the open menu at once  
2. STOP — IMPLEMENTED  
3. Replay — IMPLEMENTED  
4. Translate + Speak — PLACEHOLDER (`SHOW_INCOMPLETE_AI_MENU`)  
5. Summarize + Speak — PLACEHOLDER  
6. Hide sidebar — IMPLEMENTED  
7. Open AI Speech — IMPLEMENTED  

Hide by flag; do not delete slots or reorder.

## Timeout

- **Auto-tuck 4s** after the last touch: the sidebar tucks back to a half-peek at the edge (still visible + tappable). Tuck, NOT hide.
- Closing the expand menu also schedules the 4s tuck (a system-driven dismiss used to leave the bubble popped out forever — stale `menuPopup` reference; fixed 2026-12-02).
- Menu stays **~2s** after a mode-toggle tap, then closes.
- The 8-minute auto-hide is **deleted** (`IdleReadyTimeout` removed, not just disabled).

## Two positions (concept — future, not implemented)

1. **Edge sidebar (current):** the bubble lives docked at the screen edge (half-peek, `EdgeIdle`), auto-tuck 4s after no touch.
2. **Free bubble (future):** if the user drags the bubble off the sidebar it becomes a free bubble (no longer tucks to the edge); dragging it back to the edge tucks it into the sidebar again. Concept only — no code.

Detail: `docs/FEATURES/SMART_SIDEBAR.md` §8 · `docs/ARCHITECTURE.md` §12.5 (same content in `docs/ARCHITECTURE-old-chatGPT-initial.md` §12).

## Appearance

Presets Blue | Purple | Pearl | Dark. Opacity + optional auto-rotate.  
`DEV_VISUAL_TRIAL_ENABLED = false`.

---

## Forbidden

Chat-head primary UX · tap = Pause/Resume · overlay owns TTS · negative-X retract needing NO_LIMITS · feature ON ⇒ always visible
