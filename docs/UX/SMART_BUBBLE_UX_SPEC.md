# 💬 SMART_BUBBLE_UX_SPEC.md

**Project:** SeeLess AI Speech  
**Version:** 0.2  
**Status:** LOCKED
**Last Updated:** 2026-09-07  
**Document Role:** Complete user-facing Smart Bubble experience

**Depends on:** APP_UX_OVERVIEW, Design System, ARCHITECTURE (behavior must not contradict)

---

## 1. Purpose

Specify the full user-facing Smart Bubble experience: appearance, interaction, states, edge docking, timeout, Features Menu, accessibility, and errors.

Formal machine: `STATE_MACHINE/SMART_BUBBLE_STATE.md`  
Feature description: `FEATURES/SMART_BUBBLE.md`

This document owns **UX behavior and presentation**, not architecture redesign.

---

## Presentation states (Phase 7.9)

| State | Visual |
|-------|--------|
| Hidden | No window |
| EdgeIdle | Half-retracted edge tab |
| Active | Full edge control (Playing/Paused) |
| Expanded | Action menu anchored to edge control |

Quick Ball principles: minimal obstruction, edge dock, not chat-head.


## 2. Product Role

Smart Bubble is the primary **contextual** interaction surface after text capture.

It is:

- temporary
- contextual
- lightweight
- minimally draggable
- auto-collapsing / edge-docking
- hidden after inactivity
- **not** permanent
- **not** a chat head
- **not** a full-time assistant
- **not** a full-screen UI

Feature ON ≠ Bubble always visible.

---

## 3. Visibility Model

Bubble appears when there is relevant ActiveText / speech context.

Bubble hides when:

- user dismisses (if affordance exists), or
- session ends and product rules release the context

There is no inactivity auto-hide (the 8-minute `IdleReadyTimeout` was
deleted 2026-12-01). After 3s with no touch the sidebar tucks to a
half-peek instead — still visible + tappable.

Exact ActiveText release conditions are owned by product rules / state machine documents.

Playback may continue after Bubble is hidden.

---

## 4. User-Facing States (Summary)

| UX State | User meaning |
|----------|----------------|
| Hidden | Not on screen |
| Appearing | Transitioning into view |
| Floating | Visible, ready for primary tap (Speak or Fast Read, per bubble mode) |
| Docked (while playback Playing) | Speech active; Bubble docked; **primary tap = fresh capture, per bubble mode** (Speak: Capture → Speak new text; Fast Read: open Read Lite) |
| Docked while Paused | Paused; docked; **primary tap = fresh capture, per bubble mode** (not Resume) |
| Idle / Ready | Speech finished; Replay available |
| Features Menu open | Long-press expansion |

Exact transition table: state machine document.

---

## 5. Primary Interactions

### Single Tap
| Current situation | Result |
|-------------------|--------|
| Floating / EdgeIdle | Fresh capture, per bubble mode: Speak mode → Capture Clipboard Now → ActiveText → Speak from beginning; Fast Read mode → focused capture → open Read Lite (auto-play) |
| Docked while Playing | Same primary tap (fresh capture, per mode); Pause via playback controls |
| Docked while Paused | Same primary tap (fresh capture, per mode); Resume via playback controls |
| Idle / Ready | Same primary tap (fresh capture, per mode); Replay is a menu item, not the tap |

### Long Press
→ Open Features Menu (contextual actions on ActiveText)

### Drag
→ Reposition; may snap to edge (edge-dock behavior)

---

## 6. Edge Dock / Collapse

When playback enters **Playing**, Bubble **MUST dock immediately**. When **Paused**, Bubble **MUST remain Docked**. Do not wait for TTS completion to dock.

Goals:

- Get out of the user’s way
- Keep Pause/Resume on **playback control surface** (Speak tab / MediaSession / menu Replay) — not primary Bubble tap
- Preserve independent playback

Docked visual treatment follows Design System (minimal footprint, clear control).

---

## 7. Idle / Ready & Timeout

After speech completes:

- Enter Idle / Ready
- Replay remains available (menu item)
- **No auto-hide timer** — the 8-minute `IdleReadyTimeout` was deleted
  (2026-12-01); the bubble does not hide on its own. After 3s with no
  touch the sidebar tucks to a half-peek at the edge instead (still
  visible + tappable) — a tuck, not a hide.

---

## 8. Features Menu (LOCKED — 0.9.12 source)

Long press opens expand menu. **Current order:**

1. **Use Bubble For: Speak / Fast Read** — mode toggle, first row (same `bubble_mode` setting as Settings; tap flips the label in place, Capture row follows at once, menu closes ~2s later)
2. **Capture row** — opposite of the tap mode: "📖 Read From Clipboard" in Speak mode, "🔊 Speak From Clipboard" in Fast Read mode
3. **STOP** — IMPLEMENTED
4. **Replay** — IMPLEMENTED
5. **Translate + Speak** — PLACEHOLDER (`SHOW_INCOMPLETE_AI_MENU`)
6. **Summarize + Speak** — PLACEHOLDER
7. **Hide sidebar** — IMPLEMENTED
8. **Open AI Speech** — IMPLEMENTED

**Historical (not current):** menus that led with Replay only, or listed OCR + Speak / Explain + Speak / “Other future actions” as slots; the old first row "Capture Clipboard Now" (same as the tap) was replaced by the mode toggle + opposite Capture row (round #2).

Primary Bubble tap is mode-dependent (Speak → Capture → Speak; Fast Read → open Read Lite and auto-play). Placeholders must not claim runtime PASS. Do not reorder or delete slots.


## 9. Relationship to Playback

- Bubble requests actions; **PlaybackController** owns playback
- Hiding Bubble does not stop speech
- System media controls remain valid
- Bubble reflects state; it does not re-implement the speech engine

---

## 10. Accessibility

- Icon-only controls need content descriptions
- State changes should be conveyable beyond color alone
- Touch targets practical for the Bubble size class
- Do not rely on hover or precision-only gestures as the only path

---

## 11. Errors

- Provider / playback failure: visible error treatment on Bubble or linked surface
- Offer retry when sensible
- Do not leave Bubble in an ambiguous “pretend playing” state

---

## 12. Explicit Avoidances

- Always-on floating button
- Chat-head avatar personality as core UX
- Expanding into a full assistant conversation UI
- Showing History inside the Bubble

---

## 13. Status

**LOCKED**

**Related:** FEATURES/SMART_BUBBLE · STATE_MACHINE/SMART_BUBBLE_STATE · COMPONENT_LIBRARY · COLOR_THEME · ICON_GUIDELINE · ARCHITECTURE.md


---

## Presentation vs playback (2026-09-10)

Bubble presentation states are not playback states.  
When playback is Playing or Paused, presentation **MUST** be Docked.  
Smart Bubble is a core product interaction feature, not decoration.
