# Plan card color trace — docs-full-update-FullSource-2

Source: SeeLess-AI-Speech-0.9.12-FreePlan-Stable-Release-OK-docs-full-update-FullSource-2.zip
File: android/.../ui/plan/PlanScreen.kt

## Reference tokens (PlanCard)

| Style in reference | Flags | border | fill |
|--------------------|-------|--------|------|
| Free | selected+filled | primary @ 0.75 | primaryContainer @ 0.45 |
| Plus | popular | primary | primary @ 0.10 |
| Pro | none | outlineVariant | Transparent |

## Applied mapping (HomeUX-PureDark hierarchy)

| Card | Style | Tokens used |
|------|-------|-------------|
| Free | Neutral | outlineVariant / Transparent |
| Plus | StrongHighlight (+ POPULAR) | Free-ref: primary@0.75 + primaryContainer@0.45 |
| Pro | SoftHighlight | Plus-ref: primary + primary@0.10 |

No new HEX invented; alphas taken from FullSource-2 PlanCard branches.
