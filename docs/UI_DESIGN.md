# UI_DESIGN.md

**Version:** 0.3 (0.9.10-dev)

## Shell

- **Header:** compact floating surface; title left; **FREE PLAN** primary-filled pill (onPrimary text) right.
- **Body:** HorizontalPager (5 tabs: Home, Read, Speak, Voices, Settings); swipe continuous except the Read tab (pager swipe off — its own left/right gestures move between sentences).
- **Bottom nav:** floating outer capsule; **selected** = single inner capsule (`secondaryContainer` pill, icon above label); unselected = icon + label (11sp, `onSurfaceVariant`).

## Voices

1. Speaking language chips (Auto-detect research-backed later)
2. **Voice (Vietnamese)** card — dropdown + sample
3. **Voice (English)** card — dropdown + sample
4. Speech rate compact chips + thin slider
5. Pitch / volume thin sliders (volume preference-only)
6. TTS Provider selection

## Plan

Full-width top bar; Free / Plus / Pro UI only — no billing.

## 0.9.11-dev notes

- Header: full-width minimal bar (not capsule), status-bar safe, moderate height.
- FREE PLAN / Plan POPULAR: shared primary fill + onPrimary language.
- Bottom nav: floating outer capsule; selected inner capsule = icon + visible label; unselected = icon + label (11sp, `onSurfaceVariant`); min touch height ~56dp row.
- About & Support rows: Rate, Share with friends (Play URL), Send feedback, Report a problem, Report an issue (GitHub Issues), Privacy Policy.
- Voice dropdowns: bodySmall value text; Default (Auto-pick best).

## 0.9.11-dev — Navigation layer

- Bottom nav = **single floating navigation layer** over page background
- Page background extends under system nav inset (no white/dark slab)
- Selected: icon **above** label inside capsule item
- Unselected: icon + label (11sp, `onSurfaceVariant`)
- 5 tabs: Home, Read, Speak, Voices, Settings; pager swipe off on Read
- Plan POPULAR: compact primary pill badge only (not full-card fill)
- Home intro: title hierarchy (headline / suffix / support lines)
- Bubble & Sidebar: shared presets Milk/Pearl/Blue/Purple + opacity + optional auto-rotate
