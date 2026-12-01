# FEATURES — Settings & persistence (0.9.12)

**Owner:** `AppFeaturePreferences` + Settings / Voices / Plan UI

## Preference table

| Preference | Default | Persisted | Used by |
|------------|---------|-----------|---------|
| active (master) | true | Yes | Pipeline gate |
| smart_bubble | true | Yes | Overlay feature |
| auto_speak | true | Yes | Best-effort AutoSpeak |
| tts_mode / tts_package | auto | Yes | Provider selection |
| theme_mode | system | Yes | Theme: `system` \| `light` \| `dark` \| `pure_dark` |
| speaking_language | auto | Yes | Speak options |
| speech_rate / pitch / volume | 1.0 | Yes | TTS options |
| voice_vi_name / voice_en_name | empty | Yes | Experiment ON only |
| voice_experiment_enabled | **false** | Yes | Manual voice UI |
| bubble_mode | `speak` | Yes (`bubble_mode`) | Bubble tap mode + menu first row + Settings "Use Bubble For" (Speak / Fast Read) |
| bubble_sidebar_preset | blue | Yes | Appearance |
| bubble_sidebar_opacity / auto_rotate / interval | — | Yes | Appearance |
| dev_paid_features_enabled / dev_test_plan | off / free | Yes | DEV entitlement only |

## Code flags

| Flag | Default | Meaning |
|------|---------|---------|
| SHOW_INCOMPLETE_AI_MENU | true | Translate/Summarize menu visibility |
| DEV_VISUAL_TRIAL_ENABLED | false | DEV color A/B |

## Reader settings (NOT in this table — in-memory only)

Speed (50–2000 WPM, default 236), font size (14–72sp, default 28sp),
words per slide (1–6, default 1), style (RSVP Focus / Basic), around-text
(off), Reader speaker (off) live in one shared `ReaderSettingsStore`
(Lite + Read Full see the same values) and are **not persisted** across
app restarts. They are set from the shared reader settings panel (gear in
the Lite topbar / Read tab top row), not from the Settings tab. Full spec:
`docs/FEATURES/READER_SPEC.md`.

## Themes (official lock — HomeUX-PureDark)

User-facing palettes:

| Theme | Page background | Surfaces / accents |
|-------|-----------------|--------------------|
| **Light** | `#F0F0F0` | Homecolors Material3 baseline |
| **Dark** | `#252628` | Homecolors Material3 baseline |
| **Pure Dark** | `#000000` | **Inherits Dark** (do not flatten cards/text to black) |

`system` follows OS Light/Dark (not a fourth independent palette).

Pure Dark is **not** a separate design — only app / Main / Plan **page background** is overridden to absolute black.

## Plan page visual hierarchy (UI only)

- **Free** — neutral: no accent border, no highlighted fill  
- **Plus** / **Pro** — highlighted: shared primary border + soft primary tint  
Not entitlement/billing logic.

## Home — Enable Smart Bubble permission card

- Light and Dark use the same `tertiaryContainer` / `onTertiaryContainer` attention treatment.  
- **Enable permission** button: primary / onPrimary — locked, do not restyle.

## Expandable Settings cards

**Privacy** and **About & support** expand/collapse like Home **Khám phá SeeLess** (header tap; in-card content; no new screen).

## Experiment OFF

Clears manual VI/EN voices; does not reset rate/pitch/volume/language/provider.

## Entitlement

`EntitlementResolver` + `DevTestEntitlementSource` only. **Play Billing NOT IMPLEMENTED.**
