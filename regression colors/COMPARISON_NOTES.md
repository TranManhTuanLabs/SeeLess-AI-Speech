# Color baseline comparison — 0.9.6 vs 0.9.12

## Source
- Baseline ZIP: `SeeLess-AI-Speech-0.9.6-Stability-UX.zip`
- Extracted: `Theme.kt`, `COLOR_THEME.md`

## Finding
0.9.6 `Theme.kt` was a **placeholder** using Material3 default `lightColorScheme()` / `darkColorScheme()` with no custom HEX mapping.

Therefore “color regression” cannot copy a fixed 0.9.6 HEX table. Current 0.9.12 semantic palette remains the implementation source of truth, with explicit product exceptions:

| Role | Decision |
|------|----------|
| Light `background` | **#F0F0F0** (exception) |
| Dark `background` | **#252628** (keep current) |
| Pure Dark `background` | **#000000** only; surfaces/accents = Dark |
| Permission panel `tertiaryContainer` | **#3E2F61** unchanged Light+Dark |
| Primary / selected / nav / chips | Keep current semantic roles (Material-aligned Light primary #6750A4) |

## Applied in Homecolors checkpoint
- Home micro UX (alignment / hierarchy / bold)
- Theme option: PureDark
- Light page bg #F0F0F0
- Pure Dark page bg #000000
