# Color regression matrix — 0.9.6 → 0.9.12 Homecolors

## Method
0.9.6 `Theme.kt` = Material3 `lightColorScheme()` / `darkColorScheme()` defaults only.
0.9.6 bottom nav = `NavigationBar` + `NavigationBarItem` (Material defaults).
0.9.6 chips/buttons = default FilterChip / Button (Material defaults).

Current 0.9.12 maps those roles explicitly in `Theme.kt` + floating nav selected state.

## Exceptions (intentional — not 0.9.6)
| Area | Value |
|------|--------|
| Light background | #F0F0F0 |
| Dark background | #252628 |
| Pure Dark background | #000000 |
| Permission panel tertiaryContainer | #3E2F61 (Light+Dark) |

## Matrix (key roles)

| Area | Element | 0.9.6 Light | Current Light | 0.9.6 Dark | Current Dark | Action |
|------|---------|-------------|---------------|------------|--------------|--------|
| Page | background | Material #FFFBFE | **#F0F0F0** (exception) | Material #1C1B1F | **#252628** (exception) | EXCEPTION |
| Page | Pure Dark bg | n/a | n/a | n/a | **#000000** | NEW option |
| Surface | surface | #FFFBFE | #FFFBFE | #1C1B1F | #1C1B1F | ALIGN M3 |
| Text | onSurface | #1C1B1F | #1C1B1F | #E6E1E5 | #E6E1E5 | ALIGN M3 |
| Text | onSurfaceVariant | #49454F | #49454F | #CAC4D0 | #CAC4D0 | ALIGN M3 |
| Primary | purple | #6750A4 | #6750A4 | #D0BCFF | #D0BCFF | ALIGN M3 |
| Primary | onPrimary | #FFFFFF | #FFFFFF | #381E72 | #381E72 | ALIGN M3 |
| Selected | primaryContainer | #EADDFF | #EADDFF | #4F378B | #4F378B | ALIGN M3 (was #3E2F61) |
| Selected | onPrimaryContainer | #21005D | #21005D | #EADDFF | #EADDFF | ALIGN M3 |
| Nav indicator | secondaryContainer | #E8DEF8 | #E8DEF8 | #4A4458 | #4A4458 | ALIGN M3 |
| Nav selected icon/text | onSecondaryContainer | #1D192B | #1D192B | #E8DEF8 | #E8DEF8 | ALIGN M3 |
| Nav unselected | onSurfaceVariant | #49454F | #49454F | #CAC4D0 | #CAC4D0 | ALIGN M3 |
| Floating bar surface | surfaceContainerHigh | M3 computed | M3 computed | M3 computed | M3 computed | KEEP semantic |
| Voices/FilterChip selected | primaryContainer | M3 default | M3 tokens | M3 default | M3 tokens | via Theme |
| Voices speed chips | primaryContainer | M3 default | M3 tokens | M3 default | M3 tokens | via Theme |
| Speak Buttons | primary / onPrimary | M3 default | M3 tokens | M3 default | M3 tokens | via Theme |
| Settings chips | primaryContainer | M3 default | M3 tokens | M3 default | M3 tokens | via Theme |
| Permission panel | tertiaryContainer | n/a (later) | #3E2F61 | n/a | #3E2F61 | EXCEPTION preserved |

## Bottom floating nav mapping
0.9.6 `NavigationBarItem` selected indicator → `secondaryContainer`  
Current `NavCapsuleItem` selected bg → `secondaryContainer` (full, not 0.40 alpha on #3E2F61)  
Selected icon/label → `onSecondaryContainer`  
Unselected → `onSurfaceVariant`

## Previous unintentional divergence (fixed this pass)
| Token | Was (custom) | Now (M3 / 0.9.6 direction) |
|-------|--------------|----------------------------|
| Dark primaryContainer | #3E2F61 | #4F378B |
| Dark secondaryContainer | #3E2F61 | #4A4458 |
| Dark primary | #D0B6FF | #D0BCFF |
| Dark surface | #34333A | #1C1B1F |
| Nav selected alpha | secondaryContainer @ 0.40 | secondaryContainer full |
