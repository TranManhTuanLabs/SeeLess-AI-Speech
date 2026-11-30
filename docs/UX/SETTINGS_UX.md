# ⚙️ SETTINGS_UX.md

**Project:** SeeLess AI Speech  
**Version:** 0.1  
**Status:** LOCKED
**Last Updated:** 2026-09-07  
**Document Role:** Settings structure and UX principles

**Depends on:** APP_UX_OVERVIEW.md

---

## 1. Purpose

Define Settings information architecture. Reflect current scope and clearly mark future-phase items so agents do not treat them as shipped.

---

## 2. Settings Principles

- Minimal configuration required for basic speech
- AI / API optional
- Smart Bubble preferences must not force permanent visibility
- Theme follows system by default
- Future features appear only as appropriately labeled future options or remain absent until phase

---

## 3. Suggested Structure

```
Settings
├── Smart Bubble
│   ├── Enable Smart Bubble (feature)
│   └── (behavior preferences consistent with locked rules)
├── Speech
│   ├── Speech rate (if exposed)
│   └── Related speech options
├── Voice
│   └── Shortcut into Voice selection
├── Appearance
│   └── Theme: System / Light / Dark
├── AI / API
│   ├── Provider
│   ├── API Key
│   └── Model (optional override)
├── Accessibility
│   └── Accessibility Shortcut (when in product phase)
├── Permissions / System
│   └── Overlay, notifications, etc. as needed
└── About
    ├── Version
    └── Legal / credits
```

Exact rows may be refined; structure must remain restrained.

---

## 4. Smart Bubble Settings Notes

- Enabling the feature ≠ Bubble always on screen
- Preferences must respect contextual visibility, edge-dock, and timeout rules
- Do not offer “permanent chat head” mode

---

## 5. AI / API Settings Notes

- Not required for core Capture → Speak
- Store secrets securely (implementation concern)
- Clear empty state when not configured
- AI/API section exists only when the AI phase is implemented, or remains an inactive/planned capability until then

---

## 6. Future-Phase Honesty

Do not present OCR, Inline Speak, or unshipped providers as active Settings destinations unless the phase has started and documentation is updated.

---

## 7. Status

**LOCKED**

**Related:** APP_UX_OVERVIEW · VOICE_UX · FEATURES/SMART_BUBBLE · CONTRACTS/AI_PROVIDER · MASTER_PLAN phases
