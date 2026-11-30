# STATE_MACHINE — Smart Bubble presentation (0.9.12)

**Owner:** `SmartBubbleController` + `BubbleAffordanceMapper` + `SmartSidebarOverlayManager`  
**Independent of:** `SpeechSessionState` (playback)

---

## States

```text
Hidden ──► EdgeIdle ──► Active ──► Expanded
   ▲          │            │           │
   └──────────┴────────────┴───────────┘  (hide / timeout policy / feature off)
```

| State | When |
|-------|------|
| Hidden | Feature off, no overlay permission, or no presentable context |
| EdgeIdle | Ready to capture / idle with surface shown (half-retract) |
| Active | Playing or Paused (full edge tab) |
| Expanded | Long-press menu |

**Invariant:** Playing ∨ Paused ⇒ Active (Docked). Model position/visibility separately from playback to avoid exponential combined states.

---

## Events

| Event | Effect |
|-------|--------|
| ActiveText usable | May show EdgeIdle |
| Playback Playing/Paused | Active |
| Playback completed | EdgeIdle if text remains |
| Primary tap | Capture+Speak (not pause) |
| Long-press | Expanded |
| Hide / feature off | Hidden |
| Idle timeout | Removed 2026-12-01 — no auto-hide; bubble stays until the user hides it |
| Drag release | Snaps to the nearest edge; tucks to EdgeIdle half-peek when idle, full tab while Playing/Paused |

Dismissing UI **does not** stop playback.
