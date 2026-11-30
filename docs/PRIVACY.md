# Privacy — SeeLess AI Speech

**Last Updated:** 2026-09-07

## Data practices (product design)

- Clipboard text is read only when the user/app explicitly captures (no continuous background polling).
- ActiveText is in-memory session context, not a persistent History/Saved Text library.
- Speech uses on-device Android TTS by default.
- Optional AI features require a user-supplied API key; keys must not be hardcoded.
- Overlay permission is used only for the contextual Smart Bubble.
- Accessibility service is narrowly scoped and does not continuously monitor screen content.

## Production release

Replace this document with jurisdiction-specific privacy policy text before Play Store publication.
