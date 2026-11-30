# 🧩 COMPONENT_LIBRARY.md

**Project:** SeeLess AI Speech  
**Version:** 0.1  
**Status:** LOCKED (minor clarifications applied)  
**Last Updated:** 2026-09-07  
**Document Role:** Reusable UI component inventory, hierarchy, variants, states, and rules

**Depends on:**  
- APP_DESIGN_LANGUAGE.md (LOCKED)  
- COLOR_THEME.md (LOCKED)  
- ICON_GUIDELINE.md (LOCKED)

---

## 1. Purpose

This document defines the reusable UI component system for SeeLess AI Speech.

It establishes:

- Component inventory and hierarchy
- Variants and states
- Semantic color / token usage
- Typography roles
- Sizing and touch-target principles
- Accessibility baseline
- Smart Bubble component variants
- Navigation, buttons, surfaces, rows, menus, speech controls

It does **not** define:
- Implementation code (Compose / XML / classes)
- Exact asset filenames
- Architecture or module boundaries
- Full screen flows (see UX documents)

---

## 2. Design System Alignment

All components must obey:

- System utility positioning
- Speech-first priority
- Minimal / restrained visual language
- Contextual (not permanent) presence for overlays
- Semantic color tokens from COLOR_THEME
- Icon rules from ICON_GUIDELINE
- Light and Dark themes

---

## 3. Component Hierarchy (High-Level)

```
Foundation
├── Color tokens (COLOR_THEME)
├── Icon set (ICON_GUIDELINE)
├── Typography roles
└── Spacing / sizing scale

Surfaces
├── Screen background
├── Surface / card
├── Sheet / bottom sheet
└── Overlay / scrim

Controls
├── Primary button
├── Secondary / text button
├── Icon button
├── Speech control button (Speak / Pause / Resume / Replay)
└── Toggle / switch

Navigation
├── Bottom navigation bar
├── Navigation item (selected / unselected)
└── Top app bar (if used)

Lists & Settings
├── Settings row
├── Section header
├── List item
└── Divider

Speech-specific
├── Smart Bubble (Floating)
├── Smart Bubble (Docked / Edge-docked)
├── Smart Bubble (Idle / Ready)
├── Features Menu (long-press expansion)
└── Speech status indicator

Feedback
├── Progress / indeterminate indicator (speech preparing)
├── Error banner / inline error
└── Empty / calm idle state
```

---

## 4. Typography Roles

| Role | Usage |
|------|--------|
| `display` | Rare; large emphasis if ever needed |
| `title` | Screen titles, major section titles |
| `headline` | Card / block titles |
| `body` | Primary readable content |
| `label` | Buttons, navigation labels, short actions |
| `caption` | Supporting / secondary text, timestamps if any |
| `overline` | Section labels (optional, restrained) |

Prefer platform typefaces. Maintain clear hierarchy and bilingual (EN/VI) readability. Exact type scale (sp values) is an implementation detail once this document is locked.

---

## 5. Sizing & Spacing Principles

- Prefer a consistent spacing scale (e.g. 4 / 8 / 12 / 16 / 24 / 32 dp equivalents)
- Primary interactive controls should meet platform touch-target expectations (commonly ≥ 48 dp)
- Smart Bubble must remain compact; primary control must still be tappable
- Edge-docked Bubble prioritizes minimal footprint over large touch padding
- Smart Bubble may minimize visual footprint, but interactive hit areas should preserve accessibility requirements where practical
- Dense packing is discouraged on primary screens

Exact numeric tokens may be refined during implementation; principles above are binding.

---

## 6. Touch Target & Accessibility Baseline

- Interactive elements should be reachable and activatable without precision strain
- Speech primary actions (Speak / Pause / Resume / Replay) must remain clear in both themes
- Do not rely on color alone for state (pair with icon / label)
- Support system font scaling where practical
- Content descriptions / accessibility labels required for icon-only controls
- Vietnamese and English labels must both remain usable

---

## 7. Buttons

### 7.1 Primary Button
- Used for the main speech-related action on a screen
- Uses `primary` / `on-primary` tokens
- High emphasis, restrained usage

### 7.2 Secondary / Text Button
- Lower emphasis actions
- Neutral or text-style treatment

### 7.3 Icon Button
- Compact actions
- Must include content description
- Used in app bars, rows, Bubble secondary actions if any

### 7.4 Speech Control Button
Specialized control for:
- Speak
- Pause
- Resume
- Replay

Rules:
- Instantly recognizable (see ICON_GUIDELINE)
- Pairs with `state-playing` / `state-paused` / `state-idle`
- Dominant on Smart Bubble
- May appear on Speak screen and media-related surfaces

---

## 8. Navigation Components

### Bottom Navigation
Current preferred structure (from locked product direction):

- Home
- Speak
- Voice
- Settings
- (Other / Future features may be added later without redesigning the system)

Rules:
- Selected / unselected states clearly distinguishable
- Icons follow ICON_GUIDELINE
- Labels support EN + VI
- Navigation does not own speech playback state
- Navigation changes should not implicitly stop active speech playback

### Top App Bar
- Optional per screen
- Keep minimal; avoid heavy chrome

---

## 9. Surfaces, Cards, Sheets

- **Background**: screen root
- **Surface / Card**: grouped content, restrained elevation or border
- **Bottom sheet / menu**: Features Menu, selection sheets
- **Scrim**: behind modal surfaces

Avoid heavy decorative cards. Prefer calm, readable grouping.

---

## 10. Settings Rows & Lists

- Standard settings row: icon (optional) + title + supporting text + control/trailing
- Section headers for grouping (Speech, Smart Bubble, AI / API, About, …)
- Dividers quiet (`outline-variant`)
- Do not invent History / Saved Text list components

---

## 11. Smart Bubble Components

### 11.1 Floating Bubble
- Appears when relevant ActiveText / speech context exists
- Primary control: Speak (or current contextual action)
- Lightweight, draggable, may snap toward edge
- Uses restrained surface + primary/state treatment

### 11.2 Docked / Edge-docked Bubble
- Enters when speech starts (or when user docks)
- Minimal visual footprint
- Primary control switches to Pause / Resume according to playback state
- Must remain readable and tappable

### 11.3 Idle / Ready Bubble
- After speech ends, while ActiveText remains available for Replay
- Primary control: Replay
- Subject to 8-minute inactivity timeout → Hidden

### 11.4 Features Menu
- Opened by long-press
- Contextual actions on current ActiveText (Speak, future Translate + Speak, Summarize + Speak, …)
- Lightweight sheet/menu, not a full application panel
- Does not become a permanent assistant UI

### 11.5 Visibility Rule
Feature ON ≠ Bubble always visible.  
Bubble is contextual. See UX and state-machine documents for full lifecycle.

---

## 12. Speech Status Indicators

- Optional compact indicator for Preparing / Playing / Paused / Error
- Prefer integration with Bubble state and system media rather than duplicate chrome
- Error states use `state-error` / `error` tokens and clear messaging

---

## 13. Feedback Components

- Inline error / retry where speech or provider fails
- Calm empty states (no text history to fill space)
- Indeterminate progress only when useful (e.g. preparing speech), never blocking unnecessarily

---

## 14. Component States (Generic)

Most interactive components support:

- Enabled
- Disabled
- Pressed / Active
- Focused (where relevant)
- Error (where relevant)

Speech controls additionally map to:

- Playing
- Paused
- Idle / Ready
- Error

These are presentation states only. Lifecycle transitions are defined in STATE_MACHINE documents.

---

## 15. Semantic Color Usage (Summary)

| Component concern | Token guidance |
|-------------------|----------------|
| Screen background | `background` |
| Cards / sheets | `surface` / `surface-variant` |
| Primary CTA | `primary` / `on-primary` |
| Playing | `state-playing` |
| Paused | `state-paused` |
| Idle / Ready | `state-idle` or neutral + Replay affordance |
| Error | `state-error` / `error` |
| Borders | `outline` / `outline-variant` |
| Secondary text | `on-surface-variant` |

---

## 16. What Component Library Explicitly Avoids

- Permanent floating chat-head component
- History / Saved Text list or library components
- Heavy dashboard widgets
- Decorative illustration components as core UI
- Duplicate media control systems that fight system MediaSession UI
- Components that imply always-on listening or always-visible assistant

---

## 17. Relationship to Other Documents

| Document | Ownership |
|----------|-----------|
| APP_DESIGN_LANGUAGE | Philosophy |
| COLOR_THEME | Color tokens |
| ICON_GUIDELINE | Icon shapes & usage |
| COMPONENT_LIBRARY (this) | Reusable components & rules |
| UX/* | Screen flows & interaction |
| FEATURES/* | Feature behavior |
| STATE_MACHINE/* | Formal states |

---

## 18. Agent Guidance

1. Prefer existing components over inventing new ones.
2. Keep Smart Bubble variants minimal and state-driven.
3. Use semantic tokens; do not hard-code colors.
4. Do not introduce History UI components.
5. Defer Compose/XML structure and exact dp values to implementation after lock.
6. Future AI action entries in Features Menu are placeholders until those features are specified.

---

## 19. Status

**LOCKED** — minor clarifications applied after Human review notes.

Next: UX documents (APP_UX_OVERVIEW → … → SMART_BUBBLE_UX_SPEC).

---

**Related:** APP_DESIGN_LANGUAGE · COLOR_THEME · ICON_GUIDELINE · docs/UX/* · docs/FEATURES/SMART_BUBBLE.md
