# SMART_BUBBLE_EVOLUTION.md

**Purpose:** Permanent engineering memory so agents do not re-investigate docking/flash regressions.  
**Baseline code:** 0.9.12-FreePlan-Stable-Release-OK

---

## Timeline (condensed)

1. **Circular / simple overlay** → product moves to edge **Smart Sidebar** (Quick Ball interaction model, not visual clone).
2. **Flash regression:** system status/navigation bar flash when showing overlay; tied to aggressive window flags including **`FLAG_LAYOUT_NO_LIMITS`**.
3. **Flash fix:** remove `FLAG_LAYOUT_NO_LIMITS`; keep `NOT_FOCUSABLE | LAYOUT_IN_SCREEN | NOT_TOUCH_MODAL`. **Protected — do not reintroduce NO_LIMITS for peek.**
4. **Dock regression after flash fix:** negative-X half-retract no longer safe (system clamps); wrong metrics (`currentWindowMetrics`) undersized vs overlay space on HyperOS → snap short of edge.
5. **Investigation:** GOOD vs FIRST_BAD vs CURRENT snapshots under isolated `SMART_BUBBLE_REGRESSION_INVESTIGATION/` (not product SOT).
6. **DockRestore:** `maximumWindowMetrics` / `getRealMetrics` + **width-shrink** half-retract + pin to edge.
7. **Virtual hit padding:** `HIT_PADDING_DP = 28` so docked visual stays narrow but tappable.
8. **Stable:** 0.9.11-minor-fix dock + 0.9.12 baseline.

---

## Root causes (locked)

| Issue | Cause | Final solution |
|-------|--------|----------------|
| Bar flash | `FLAG_LAYOUT_NO_LIMITS` / focus-related flags | No NO_LIMITS |
| Missed edge | `currentWindowMetrics` ≠ overlay coords | `maximumWindowMetrics` / real metrics |
| Half-retract | Negative X clamped without NO_LIMITS | Shrink visual width, x pinned on-screen |
| Hard to tap when docked | Hit box == visual peek width | Invisible inner hit padding |

---

## Must never revert

- Re-adding `FLAG_LAYOUT_NO_LIMITS` “just for peek”
- Using only `currentWindowMetrics` for snap
- Equating visual width with touch width
- Making primary Bubble tap Pause/Resume

---

## Constants (0.9.12 source)

```text
TAB_WIDTH_DP = 36
HIT_PADDING_DP = 28
TAB_HEIGHT_DP = 120
DEV_VISUAL_TRIAL_ENABLED = false
SHOW_INCOMPLETE_AI_MENU = true
```
