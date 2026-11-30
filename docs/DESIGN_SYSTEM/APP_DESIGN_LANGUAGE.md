# 🎨 APP_DESIGN_LANGUAGE.md

**Project:** SeeLess AI Speech  
**Version:** 0.1  
**Status:** LOCKED
**Last Updated:** 2026-09-07  
**Document Role:** Visual language and design principles for the application UI and Smart Bubble

---

## 1. Purpose

This document defines the high-level design language of SeeLess AI Speech.

It establishes the visual and interaction philosophy that all subsequent Design System documents (`COLOR_THEME`, `ICON_GUIDELINE`, `COMPONENT_LIBRARY`) and UX specifications must follow.

It does **not** define specific colors, icon sets, or component implementations. Those belong in the sibling Design System documents.

---

## 2. Design Intent

SeeLess AI Speech should feel like a **system utility**, not a traditional content application.

The design language prioritizes:

- Clarity over decoration
- Speed over ceremony
- Contextual appearance over permanent presence
- Restraint over visual density
- Native Android feel with Apple-inspired simplicity

The user should be able to start speech and immediately return to what they were doing with minimal visual or cognitive interruption.

---

## 3. Core Design Principles

### 3.1 Speech-First

Every visual decision must support the primary job:

> Turn text into speech quickly.

UI that does not help the user start, control, or understand speech is secondary and must remain restrained.

### 3.2 Minimal & Restrained

- Prefer fewer elements over more
- Prefer quiet surfaces over busy layouts
- Prefer short, clear labels
- Avoid decorative illustrations, heavy gradients, or ornamental chrome unless they serve a clear functional purpose

The interface should feel calm and purposeful.

### 3.3 Contextual, Not Permanent

- Smart Bubble appears only when there is relevant text/speech context
- Smart Bubble is temporary and auto-collapses / edge-docks
- No permanent floating assistant or always-on overlay
- Feature ON ≠ Bubble always visible

Visual presence must match functional relevance.

### 3.4 Native Android + Apple-Inspired Clarity

- Follow Android platform conventions for navigation, system bars, gestures, and Material behavior where appropriate
- Borrow the clarity, spacing discipline, and reduced visual noise of modern Apple-style product UX
- Do not copy iOS components or violate Android platform expectations
- The result should feel native on Android while remaining clean and restrained

### 3.5 Bilingual by Design

The UI supports English and Vietnamese from the start.

- Layout must accommodate typical Vietnamese text length
- Labels and hierarchy must remain clear in both languages
- Design language must not assume English-only short strings

### 3.6 System Integration Preference

When Android or OEM system surfaces can present media controls or notifications, prefer integrating with those surfaces rather than inventing parallel visual systems.

The app’s own UI should not compete with system media presentation.

---

## 4. Visual Hierarchy Principles

1. **Primary action** is always the most visible and easiest to reach (Speak / Pause / Resume / Replay).
2. **Secondary actions** (settings, voice selection, future AI actions) remain accessible but visually quieter.
3. **Tertiary information** (status, provider name, technical details) must not dominate the interface.
4. Empty or idle states should feel intentional and calm, not incomplete.

---

## 5. Spatial & Density Principles

- Prefer generous but purposeful spacing
- Avoid dense lists of controls on primary screens
- Smart Bubble must remain small and lightweight in both Floating and Docked states
- Edge-docked Bubble should occupy minimal screen real estate
- Main app screens should feel open rather than packed

---

## 6. Motion & Transition Principles

Motion should be functional, short, and predictable.

- Bubble appearance / disappearance: quick, non-distracting
- Collapse to edge-dock: smooth and short
- State changes (Playing ↔ Paused ↔ Idle/Ready): clearly readable but not theatrical
- Prefer system-native or simple easing over custom elaborate animations
- Motion must never delay speech startup

---

## 7. Smart Bubble Design Language

Smart Bubble is the primary contextual surface. Its visual language must reinforce:

| Characteristic | Design implication |
|----------------|--------------------|
| Temporary | No persistent branding chrome |
| Contextual | Appears only with relevant ActiveText |
| Lightweight | Minimal size, minimal visual weight |
| Edge-dock capable | Must remain readable when collapsed to edge |
| Not a chat head | Avoid messaging-app visual patterns |
| Not a full assistant | No permanent avatar or large expanded panel by default |

Long-press Features Menu is an expansion of the same lightweight surface, not a separate heavy UI.

Detailed interaction and state visuals belong in:

- `docs/UX/SMART_BUBBLE_UX_SPEC.md`
- `docs/FEATURES/SMART_BUBBLE.md`
- `docs/STATE_MACHINE/SMART_BUBBLE_STATE.md`

---

## 8. Main App Design Language

The main application uses bottom navigation as the current preferred structure:

- Home
- Speak
- Voice
- Settings
- (Other / Future features)

Screens should feel:

- Clean
- Minimal
- Modern
- Native Android
- Speech-oriented

The main app is a control and configuration surface. It is not the primary place where speech is initiated in the core clipboard → Bubble flow.

---

## 9. Typography Principles

- Prefer system / platform typefaces for native feel and performance
- Clear hierarchy: title → body → supporting / caption
- Adequate contrast and size for readability in both English and Vietnamese
- Avoid decorative or highly stylized typefaces
- Specific type scale belongs in `COMPONENT_LIBRARY.md` / related documents

---

## 10. Color Principles (High-Level)

- Support light and dark themes
- Primary accent should support the speech action without competing with system media UI
- Semantic colors for Playing / Paused / Error / Idle must be clearly distinguishable
- Avoid overly saturated or high-contrast decorative use of color
- Exact palette belongs in `COLOR_THEME.md`

---

## 11. Icon Principles (High-Level)

- Prefer simple, recognizable, platform-consistent icons
- Speech-related actions (Speak, Pause, Resume, Replay) must be instantly legible
- Avoid overly detailed or illustrative icons in the Bubble
- Exact icon set and usage rules belong in `ICON_GUIDELINE.md`

---

## 12. What This Design Language Explicitly Avoids

- Heavy skeuomorphism
- Permanent floating button / chat-head style presence
- Dense dashboard aesthetics
- Visual competition with system media controls
- Decorative illustrations that do not aid comprehension
- iOS-only component patterns that break Android conventions
- Visual language that implies the app is a note-taking, reader, or full AI assistant product

---

## 13. Relationship to Other Documents

| Document | Responsibility |
|----------|----------------|
| `APP_DESIGN_LANGUAGE.md` (this file) | High-level visual & interaction philosophy |
| `COLOR_THEME.md` | Exact colors, themes, semantic tokens |
| `ICON_GUIDELINE.md` | Icon set, sizes, usage rules |
| `COMPONENT_LIBRARY.md` | Concrete UI components and variants |
| `docs/UX/*` | Flows, screens, interaction details |
| `docs/FEATURES/SMART_BUBBLE.md` | Feature behavior of the Bubble |
| `docs/ARCHITECTURE.md` | Technical boundaries (must not be contradicted) |

---

## 14. Agent Guidance

When implementing or specifying UI:

1. Prefer the quieter, clearer solution.
2. Keep Smart Bubble visually lightweight.
3. Do not introduce permanent on-screen chrome.
4. Do not invent visual systems that conflict with Android system media presentation.
5. Keep English and Vietnamese labels equally considered.
6. Defer exact tokens (color values, icon assets, component sizes) to the specialized Design System documents.

---

## 15. Status & Next Steps

**Status:** LOCKED

After this document is locked:

→ `COLOR_THEME.md`  
→ `ICON_GUIDELINE.md`  
→ `COMPONENT_LIBRARY.md`

---

**Related documents**

- AI_CONTEXT.md (product vision & visual direction)
- docs/MASTER_PLAN.md
- docs/ARCHITECTURE.md
- docs/PROJECT_STATE.md
- docs/TASK_QUEUE.md
- docs/DESIGN_SYSTEM/COLOR_THEME.md (next)
- docs/DESIGN_SYSTEM/ICON_GUIDELINE.md
- docs/DESIGN_SYSTEM/COMPONENT_LIBRARY.md
