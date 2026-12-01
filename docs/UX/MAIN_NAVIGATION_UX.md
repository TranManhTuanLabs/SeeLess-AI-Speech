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
| **Read** | RSVP reader (Read Full) — in-app reading + listening |
| **Speak** | Manual text input / paste / speak |
| **Voices** | Voice and speech engine related selection |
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
- Form: one floating capsule layer overlaid on content (not a standard
  bottom bar); selected item is a `secondaryContainer` pill with icon
  above label, unselected items show icon + label in `onSurfaceVariant`
- Pager swipe is off on the Read tab — its own left/right gestures move
  between sentences; the bottom nav still switches tabs

---

## 5. Relationship to Smart Bubble

- Opening the main app does not require dismissing an active speech session
- Bubble visibility follows its own contextual rules (see SMART_BUBBLE_UX_SPEC)
- User may configure Bubble-related preferences in Settings without making Bubble permanently visible
- Navigating between Home / Read / Speak / Voices / Settings does not redefine ActiveText by itself
- The Read tab is the in-app reader (Read Full); its top row shows the Active text (1 line, ellipsis) + icon-only Refresh / Open Lite / gear. Full button spec: `docs/FEATURES/READER_SPEC.md`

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
