# 🧭 MAIN_NAVIGATION_UX.md

**Project:** SeeLess AI Speech  
**Version:** 0.1  
**Status:** LOCKED
**Last Updated:** 2026-09-07  
**Document Role:** Main app navigation structure and principles

**Depends on:** APP_UX_OVERVIEW.md, Design System

---

## 1. Purpose

Define bottom navigation destinations, hierarchy, selected/unselected behavior, and the relationship between the main app shell and the contextual Smart Bubble.

---

## 2. Preferred Navigation Structure

Bottom navigation (current preferred direction):

| Destination | Purpose |
|-------------|---------|
| **Home** | Lightweight entry, status, guidance |
| **Speak** | Manual text input / paste / speak |
| **Voice** | Voice and speech engine related selection |
| **Settings** | App configuration |

Optional future slot: Other / Future features — only when a real feature earns a destination.

Final structure may evolve after usability review; documentation uses this preferred model.

---

## 3. Navigation Principles

1. Main app is a **control and configuration surface**, not the primary clipboard→speak path.
2. Navigation must remain simple and speech-oriented.
3. Selected destination is always clear (icon + label treatment).
4. Labels support English and Vietnamese.
5. Navigation does not display permanent speech playback chrome that competes with system media UI.
6. Smart Bubble is **outside** the bottom navigation hierarchy; it is a contextual overlay.

---

## 4. Selected / Unselected Behavior

- Selected: emphasized icon/label using design system tokens
- Unselected: quieter treatment
- No heavy animation required; clarity over spectacle
- Icons follow ICON_GUIDELINE

---

## 5. Relationship to Smart Bubble

- Opening the main app does not require dismissing an active speech session
- Bubble visibility follows its own contextual rules (see SMART_BUBBLE_UX_SPEC)
- User may configure Bubble-related preferences in Settings without making Bubble permanently visible
- Navigating between Home / Speak / Voice / Settings does not redefine ActiveText by itself

---

## 6. Deep Links / Entry Points (Conceptual)

Possible entries into the main app:

- Launcher icon
- Notification / system media tap (platform-dependent)
- Settings from Bubble or system UI (if provided)
- Future Accessibility Shortcut configuration path

Clipboard capture itself should not force the main app to foreground unless the product later defines an explicit user preference.

---

## 7. Explicit Avoidances

- Tab structures that imply a content library (History, Library, Notes)
- Navigation items for unshipped future phases presented as live destinations
- Hiding core Speak access behind nested menus

---

## 8. Status

**LOCKED**

**Related:** APP_UX_OVERVIEW · HOME_UX · SPEAK_UX · VOICE_UX · SETTINGS_UX · COMPONENT_LIBRARY
