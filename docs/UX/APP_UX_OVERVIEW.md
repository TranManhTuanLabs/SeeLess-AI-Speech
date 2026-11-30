# 🧭 APP_UX_OVERVIEW.md

**Project:** SeeLess AI Speech  
**Version:** 0.1  
**Status:** LOCKED
**Last Updated:** 2026-09-07  
**Document Role:** Overall UX model and relationship between major surfaces

**Depends on:** Design System (APP_DESIGN_LANGUAGE, COLOR_THEME, ICON_GUIDELINE, COMPONENT_LIBRARY)

---

## 1. Purpose

Define the high-level UX model of SeeLess AI Speech: how the Main App, multi-source capture (Clipboard as primary daily path), ActiveText, Smart Bubble, speech playback, Voice, Settings, and future AI actions relate to each other.

This is not a screen-by-screen specification (see individual UX docs) and not a technical architecture (see ARCHITECTURE.md).

---

## 2. Product UX Positioning

SeeLess AI Speech is a **lightweight speech utility**.

It should feel closer to a system capability than a traditional reading, note, or AI chat application.

Primary user goal:

> Capture text → start speech quickly → continue what I was doing.

Home Discover may document long-press Smart Sidebar → Expand Features Menu (locked menu contract).  
Speak tab is currently framed as a testing/debugging surface, not the primary workflow.

---

## 3. Core UX Loop (Clipboard-First)

```
User sees text (any app)
        ↓
User copies text
        ↓
Controlled clipboard capture
        ↓
ActiveText created
        ↓
Smart Bubble appears (contextual)
        ↓
User taps Speak
        ↓
Speech starts via PlaybackController + SpeechProvider
        ↓
Bubble edge-docks / collapses
        ↓
Playback continues independently
        ↓
User returns to original activity
        ↓
Speech ends → Idle / Ready (Replay available)
        ↓
8 min inactivity → Bubble hides; ActiveText may be released
```

This loop is the primary experience. The Main App supports configuration, manual entry, voice selection, and settings; it is not required for the core copy → speak path.

---

## 4. Major Surfaces

| Surface | Role |
|---------|------|
| **Smart Bubble** | Primary contextual action surface after capture |
| **Main App** | Configuration, manual speak, voice, settings |
| **System media / notification** | Standard playback controls via MediaSession |
| **Accessibility Shortcut** (future phase) | Narrow system entry: speak clipboard |
| **Inline Speak** (future research phase) | Direct speak from text block |

---


External entry points (Share, ProcessText, future Accessibility Shortcut, etc.) must preserve the same ActiveText / session model where applicable.

## 5. ActiveText Model (UX)

- ActiveText is the **current contextual text**, not a library.
- There is **no History**, **no Saved Text**, **no Text Library** in the core product.
- ActiveText enables Speak and future contextual actions (Translate + Speak, Summarize + Speak, …).
- When the relevant session ends or timeout occurs, ActiveText may be released.
- A new capture creates a new contextual session.

---

## 6. Smart Bubble in the UX Model

- Temporary and contextual
- Appears when there is relevant ActiveText / speech context
- Feature ON ≠ always visible
- Floating → tap Speak → Docked while playing
- Idle / Ready after speech ends (Replay)
- Long-press → Features Menu
- 8-minute inactivity in Idle / Ready → Hidden
- Playback is independent of Bubble visibility

Detailed interaction: `SMART_BUBBLE_UX_SPEC.md`  
Feature behavior: `FEATURES/SMART_BUBBLE.md`  
Formal states: `STATE_MACHINE/SMART_BUBBLE_STATE.md`

---

## 7. Main App Structure (Current Preferred)

Bottom navigation:

- **Home** — lightweight entry / status / guidance
- **Speak** — manual text / paste / speak
- **Voice** — voice & provider related selection
- **Settings** — configuration

Navigation may evolve after usability review; this is the locked preferred direction for documentation.

Individual screen UX: HOME_UX, SPEAK_UX, VOICE_UX, SETTINGS_UX, MAIN_NAVIGATION_UX.

---

## 8. Speech Playback UX Principles

- Start speech as quickly as practical after user intent
- Playback continues if Bubble is hidden or docked
- System media controls should work where the platform supports them
- Pause / Resume / Replay must be understandable from Bubble and/or system UI
- Errors should be recoverable without trapping the user in a complex flow

Technical orchestration: PlaybackController + SpeechProvider (ARCHITECTURE + contracts).

---

## 9. Voice & Provider UX

- User may select voice / engine where multiple are available
- Core speech must work with baseline Android TTS without optional providers
- Provider failures should surface clearly and fall back when possible
- AI is **not** required for basic speech

Details: VOICE_UX.md, FEATURES/SPEECH_ENGINE.md.

---

## 10. Settings UX Scope

Settings organize:

- Smart Bubble preferences (within product rules)
- Speech / voice related options
- Theme (system / light / dark)
- AI / API configuration (optional, future-capable)
- Accessibility Shortcut (when in scope)
- About

Settings must not imply that future-phase features are already shipped.

---

## 11. Expand Features Menu (UX — 0.9.12)

Long-press menu order (source-locked):

1. Capture Clipboard Now (IMPLEMENTED)
2. STOP (IMPLEMENTED)
3. Replay (IMPLEMENTED)
4. Translate + Speak (PLACEHOLDER)
5. Summarize + Speak (PLACEHOLDER)
6. Hide sidebar (IMPLEMENTED)
7. Open AI Speech (IMPLEMENTED)

**Historical:** OCR + Speak / Explain + Speak were early roadmap ideas — **not** current menu slots.

Primary tap = Capture → Speak (not Pause/Resume). Actions use ActiveText; not a text library. AI text actions still go through SpeechProvider + PlaybackController when implemented.

---

## 12. Explicit Non-Goals (UX)

Do not design UX for:

- Persistent reading history
- Note-taking or document library
- Permanent floating assistant
- Full screen reader / general accessibility automation
- Full browser or PDF reader experience
- Always-on listening UI

---

## 13. Relationship Map

```
Clipboard / Share / ProcessText / (future OCR)
              ↓
         ActiveText
              ↓
        Smart Bubble  ←→  Features Menu
              ↓
     Action (Speak / AI→text→Speak)
              ↓
      PlaybackController
              ↓
       SpeechProvider
              ↓
    Audio + MediaSession + System UI

Main App (Home / Speak / Voice / Settings)
    supports configuration and alternate entry
    does not replace the contextual Bubble loop
```

---

## 14. Agent Guidance

1. Preserve clipboard-first as the primary path.
2. Keep ActiveText session-oriented.
3. Keep Bubble contextual and temporary.
4. Do not invent History UI.
5. Reference specialized UX docs for screen details.
6. Future features stay labeled future until their phase.

---

## 15. Status

**LOCKED**

---

**Related:** MAIN_NAVIGATION_UX · HOME_UX · SPEAK_UX · VOICE_UX · SETTINGS_UX · SMART_BUBBLE_UX_SPEC · FEATURES/* · ARCHITECTURE.md · AI_CONTEXT.md
