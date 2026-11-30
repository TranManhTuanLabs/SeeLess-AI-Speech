# 🏠 HOME_UX.md

**Project:** SeeLess AI Speech  
**Version:** 0.1  
**Status:** LOCKED
**Last Updated:** 2026-09-07  
**Document Role:** Home screen UX

**Depends on:** APP_UX_OVERVIEW.md, MAIN_NAVIGATION_UX.md

---

## 1. Purpose

Define a lightweight Home experience that helps the user understand and use SeeLess AI Speech without turning Home into a history or library screen.

---

## 2. Home Principles

- Speech utility, not a note app
- **No History / Saved Text / Text Library**
- Calm, minimal, useful
- Guide first-time users toward clipboard → Bubble → Speak
- Show concise status if helpful (e.g. Bubble enabled, last error) without clutter

---

## 3. Suggested Content Blocks (Conceptual)

1. **Primary guidance** — short explanation of copy → Bubble → Speak
2. **Quick action** — optional shortcut into Speak screen or voice status
3. **Status / health** — optional: permissions needed, provider issue, Bubble on/off (feature flag, not permanent visibility)
4. **Empty calm state** — when nothing needs attention

Home must not become a feed of past texts.

---

## 4. Interaction Notes

- Tapping guidance may navigate to Speak or relevant Settings permission screens
- Home does not own ActiveText lifecycle
- Home does not start a permanent overlay by existing

---

## 5. Explicit Non-Goals

- Recent texts list
- Favorites / saved passages
- Reading progress
- Social or discovery content

---

## 6. Status

**LOCKED**

**Related:** APP_UX_OVERVIEW · SPEAK_UX · SETTINGS_UX · FEATURES/TEXT_CAPTURE.md
