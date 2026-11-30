# 🎨 COLOR_THEME.md

**Project:** SeeLess AI Speech  
**Version:** 0.1  
**Status:** LOCKED
**Last Updated:** 2026-09-07  
**Document Role:** Color system, semantic tokens, and theme rules

**Depends on:** `APP_DESIGN_LANGUAGE.md` (LOCKED)

---

## 1. Purpose

This document defines the color system for SeeLess AI Speech.

It provides:

- Theme support (Light / Dark)
- Semantic color tokens
- Rules for usage across Main App and Smart Bubble
- Guidance for system media / notification integration

It does **not** define component structure, icon shapes, or interaction flows. Those belong in `COMPONENT_LIBRARY.md`, `ICON_GUIDELINE.md`, and UX documents.

---

## 2. Design Intent (Color)

Color must reinforce the locked design language:

- System utility, not a content or entertainment app
- Speech-first
- Minimal and restrained
- Contextual presence (especially Smart Bubble)
- Clear state communication (Playing / Paused / Idle / Error)
- Comfortable in both light and dark environments
- Compatible with Android system surfaces and media controls

Color should never compete with system media UI or create visual noise on the user’s current app.

---

## 3. Theme Model

The application supports two themes:

| Theme | Usage |
|-------|--------|
| **Light** | Default for bright environments |
| **Dark** | Default for low-light environments / system dark mode |

Theme selection follows system preference by default. User override may be offered later in Settings; exact Settings UX belongs in `SETTINGS_UX.md`.

Both themes must maintain:

- Adequate contrast for text and controls
- Clear distinction between semantic states
- Consistent meaning of accent and status colors

---

## 4. Semantic Color Roles

Colors are defined by **role**, not by raw hex values in consuming code.

### 4.1 Core Roles

| Role | Purpose |
|------|---------|
| `background` | Primary screen / surface background |
| `surface` | Elevated surfaces, cards, sheets |
| `surface-variant` | Secondary surfaces, subtle containers |
| `on-background` | Primary text / icons on background |
| `on-surface` | Primary text / icons on surface |
| `on-surface-variant` | Secondary / supporting text |
| `outline` | Borders, dividers, subtle separators |
| `outline-variant` | Quieter borders / hairlines |

### 4.2 Accent / Action Roles

| Role | Purpose |
|------|---------|
| `primary` | Main interactive accent (Speak action, key controls) |
| `on-primary` | Content on primary-colored surfaces |
| `primary-container` | Soft container using primary tint |
| `on-primary-container` | Content on primary-container |

Primary is reserved for speech-related primary actions. It must remain calm and must not dominate the entire UI.

### 4.3 Speech State Roles (Critical)

These roles communicate playback state clearly, especially on Smart Bubble and media-related surfaces.

| Role | Meaning |
|------|---------|
| `state-playing` | Speech is actively playing |
| `state-paused` | Speech is paused |
| `state-idle` | Idle / Ready (Replay available) |
| `state-error` | Error / failure state |
| `on-state-*` | Content (icon/text) on the corresponding state color |

State colors must be distinguishable from each other and from neutral surfaces in both Light and Dark themes.

### 4.4 Feedback & System Roles

| Role | Purpose |
|------|---------|
| `success` | Positive confirmation (optional, use sparingly) |
| `warning` | Caution / non-blocking issue |
| `error` | Error / destructive or failed action |
| `on-error` | Content on error surfaces |
| `scrim` | Dim overlay behind sheets / menus |

---

## 5. Smart Bubble Color Rules

Smart Bubble is a temporary, lightweight overlay. Color usage is intentionally limited.

### Rules

1. **Background** of the Bubble should be solid or near-solid with sufficient contrast against arbitrary app content underneath.
2. Prefer a restrained surface color; avoid large translucent areas that reduce legibility.
3. **Primary action** (Speak / Pause / Resume / Replay) uses `primary` or the appropriate `state-*` color.
4. State of speech is the most important signal on the Bubble:
   - Playing → `state-playing`
   - Paused → `state-paused`
   - Idle / Ready → `state-idle` (or neutral + clear Replay affordance)
   - Error → `state-error`
5. Avoid decorative color fills, gradients, or multiple competing accent colors on the Bubble.
6. Edge-docked (collapsed) state must remain readable with minimal color footprint.
7. Features Menu (long-press) may use standard surface colors; it must not introduce a second visual system.

Detailed Bubble visuals belong in `SMART_BUBBLE_UX_SPEC.md` and `COMPONENT_LIBRARY.md`.

---

## 6. Main App Color Rules

- Screens use `background` + `surface` hierarchy.
- Primary navigation and key speech actions use `primary` sparingly.
- Lists, settings rows, and secondary controls stay mostly neutral.
- Status indicators (provider, connection, AI availability) use semantic roles, not arbitrary brand colors.
- Do not create a heavy “dashboard” color treatment.

---

## 7. System Media & Notification Alignment

The app integrates with Android MediaSession and system media UI.

Color guidance:

- App-owned notification / MediaStyle presentation should remain compatible with system expectations.
- Do not force a strong brand color that conflicts with OEM media presentations.
- State colors used in-app should map conceptually to clear playing / paused semantics so system UI remains understandable.
- Exact notification styling follows platform guidelines; this document only constrains the app’s own color tokens.

---

## 8. Contrast & Accessibility

- Text and interactive elements must meet reasonable contrast against their backgrounds in both themes.
- Critical speech controls (Speak, Pause, Resume, Replay) must remain clearly visible.
- State colors must not rely on color alone; pair with icon / label where possible (icon details in `ICON_GUIDELINE.md`).
- Vietnamese and English labels must remain legible at the same sizes.

Exact WCAG targets can be refined during implementation; the principle is “clearly readable in both themes.”

---

## 9. Token Naming Convention

Prefer semantic names over literal color names in code and design references:

```
color.background
color.surface
color.primary
color.state.playing
color.state.paused
color.state.idle
color.state.error
...
```

Do not hard-code raw values in feature UI code. Map tokens through the theme system.

---

## 10. What Color System Explicitly Avoids

- Loud or highly saturated brand palettes that feel like a consumer entertainment app
- Rainbow or multi-accent decoration on the Bubble
- Color that implies permanent presence or “always listening”
- Color schemes that only work in one theme
- Relying on color alone to communicate critical speech state
- Competing with system media accent colors

---

## 11. Implementation Notes (Non-binding)

Suggested direction (for later implementation, not locked values):

- Light theme: clean neutral backgrounds, restrained primary accent
- Dark theme: deep neutral surfaces, same semantic roles with adjusted luminance
- Primary accent: calm, functional, speech-oriented (not neon, not playful)
- State colors: distinct hues or clear luminance differences for Playing / Paused / Idle / Error

Exact hex / Material 3 dynamic color decisions are deferred to implementation once this document and `COMPONENT_LIBRARY.md` are locked. Agents must not invent a full palette in feature code before tokens are defined.

---

## 12. Relationship to Other Documents

| Document | Responsibility |
|----------|----------------|
| `APP_DESIGN_LANGUAGE.md` | Design philosophy (LOCKED) |
| `COLOR_THEME.md` (this file) | Color roles, themes, usage rules |
| `ICON_GUIDELINE.md` | Icon shapes and usage (pairs with state colors) |
| `COMPONENT_LIBRARY.md` | How components apply these tokens |
| `docs/UX/SMART_BUBBLE_UX_SPEC.md` | Bubble visual states |
| `docs/ARCHITECTURE.md` | Technical boundaries |

---

## 13. Agent Guidance

When specifying or implementing UI:

1. Use semantic roles, not ad-hoc colors.
2. Keep Smart Bubble color usage minimal.
3. Make Playing / Paused / Idle / Error clearly distinct.
4. Respect light and dark themes equally.
5. Do not introduce new accent colors without updating this document.
6. Prefer system-compatible treatment for media-related surfaces.

---

## 14. Status & Next Steps

**Status:** LOCKED

After this document is locked:

→ `ICON_GUIDELINE.md` (DOC-004)  
→ then `COMPONENT_LIBRARY.md` (DOC-005)

---

**Related documents**

- docs/DESIGN_SYSTEM/APP_DESIGN_LANGUAGE.md (LOCKED)
- docs/DESIGN_SYSTEM/ICON_GUIDELINE.md (next)
- docs/DESIGN_SYSTEM/COMPONENT_LIBRARY.md
- AI_CONTEXT.md
- docs/PROJECT_STATE.md
- docs/TASK_QUEUE.md

---

## Custom Background (Developer / Testing only) — v7

Not a user-facing theme. Mechanism matches Pure Dark conceptually:

- Baseline: **Dark** semantic roles (surfaces, cards, borders, text, primary, chips, nav).
- Override: **page `background` only** via developer HEX `#RRGGBB`.
- Pure Dark stays fixed at `#000000` and is not replaced by Custom Background.
- Light is never overridden by Custom Background.
