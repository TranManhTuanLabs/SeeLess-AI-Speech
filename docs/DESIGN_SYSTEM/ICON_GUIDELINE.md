# 🎯 ICON_GUIDELINE.md

**Project:** SeeLess AI Speech  
**Version:** 0.1  
**Status:** LOCKED
**Last Updated:** 2026-09-07  
**Document Role:** Icon system, style rules, and usage guidance

**Depends on:**  
- `APP_DESIGN_LANGUAGE.md` (LOCKED)  
- `COLOR_THEME.md` (LOCKED)

---

## 1. Purpose

This document defines the icon system for SeeLess AI Speech.

It covers:

- Icon style principles
- Core speech action icons
- Smart Bubble icon rules
- Navigation and settings icons
- State pairing with color tokens
- What to avoid

It does **not** define color values (see `COLOR_THEME.md`) or full component layouts (see `COMPONENT_LIBRARY.md`).

---

## 2. Design Intent (Icons)

Icons must reinforce the locked design language:

- System utility feel
- Speech-first
- Minimal and restrained
- Instantly legible at small sizes (especially on Smart Bubble)
- Native Android conventions where appropriate
- Clear pairing with semantic state colors
- No decorative or illustrative excess

The primary job of icons in this product is to support fast recognition of speech actions and state.

---

## 3. Icon Style Principles

### 3.1 Style Direction

- Prefer **simple geometric / outlined or filled system-style** icons
- Consistent stroke weight and corner treatment within a set
- Optimized for small sizes (Smart Bubble, navigation, notification)
- Avoid highly detailed, skeuomorphic, or illustrative icons
- Prefer platform-familiar metaphors for media controls

### 3.2 Weight & Density

- Icons on Smart Bubble must remain legible when the Bubble is small or edge-docked
- Prefer fewer, clearer shapes over dense multi-element icons
- Avoid nested detail that disappears at 16–24 dp

### 3.3 Filled vs Outlined

- Primary speech actions may use filled forms for stronger affordance when active
- Navigation and secondary actions may use outlined or standard Material-style forms
- Consistency within a surface is more important than strict global fill/outline rules
- Exact variants belong in `COMPONENT_LIBRARY.md`

---

## 4. Core Speech Action Icons

These are the highest-priority icons in the product.

| Action | Purpose | Notes |
|--------|---------|--------|
| **Speak** | Start speech on current ActiveText | Primary entry action from Bubble (Floating) |
| **Pause** | Pause active playback | Shown when Playing |
| **Resume** | Resume paused playback | Shown when Paused |
| **Replay** | Replay current ActiveText | Available in Idle / Ready |
| **Stop** | Stop playback (if exposed) | Secondary; may appear in expanded controls or media session |

### Rules

1. Speak / Pause / Resume / Replay must be **instantly distinguishable** from each other.
2. Prefer standard media metaphors (play triangle, pause bars, replay arrow) unless a clearer product-specific form is justified.
3. Do not invent abstract icons for these core actions.
4. These icons pair with `state-playing`, `state-paused`, `state-idle` from `COLOR_THEME.md`.
5. Icon alone must not be the only state signal; color + optional label strengthen clarity.

---

## 5. Smart Bubble Icon Rules

Smart Bubble is the most constrained surface.

### Rules

1. **Primary control icon** (Speak / Pause / Resume / Replay) is the dominant visual element.
2. Keep secondary icons minimal or absent in the default Floating / Docked states.
3. Edge-docked state must still allow recognition of the current action/state icon.
4. Long-press Features Menu may introduce additional action icons (Translate, Summarize, etc.), but they must follow the same restrained style.
5. Do not place branding logos or decorative icons on the Bubble.
6. Avoid badge stacks or multi-icon clusters that increase visual weight.

Future Features Menu actions (Translate + Speak, Summarize + Speak, etc.) should use simple, recognizable metaphors when those features are specified. Exact icons for future actions are not locked in this document.

---

## 6. Navigation & Main App Icons

Bottom navigation (current preferred structure):

| Destination | Role |
|-------------|------|
| Home | Entry / overview |
| Speak | Speech-focused screen |
| Voice | Voice / provider related |
| Settings | Configuration |

### Rules

- Use standard, familiar navigation metaphors
- Keep style consistent with system and speech-action icons
- Selected / unselected states must be clear (color + weight/fill as defined later in components)
- Do not invent unique decorative icons for core destinations

Settings and secondary screens may use standard system-style icons for:

- Voice / engine selection
- Language
- AI / API configuration
- Permissions
- About / help

---

## 7. State Pairing with Color

Icons and color tokens work together:

| Speech State | Color Role | Icon expectation |
|--------------|------------|------------------|
| Playing | `state-playing` | Pause affordance visible |
| Paused | `state-paused` | Resume affordance visible |
| Idle / Ready | `state-idle` (or neutral) | Replay affordance visible |
| Error | `state-error` | Error / retry metaphor if shown |

Icons must remain legible on both light and dark surfaces and on the Bubble background.

Do not rely on color alone. Icon shape carries meaning even if color is imperfectly perceived.

---

## 8. Size & Touch Guidance (High-Level)

- Smart Bubble primary icon must remain clear at the Bubble’s smallest practical size
- Touch targets for interactive icons should meet platform accessibility expectations
- Exact dp sizes and touch target minimums belong in `COMPONENT_LIBRARY.md`
- Notification / MediaSession icons follow platform guidelines

---

## 9. Localization & Clarity

- Icons are language-independent; they must work for both English and Vietnamese UI
- Do not place text inside icons for core speech actions
- If a label is needed, it sits beside or below the icon (component decision)

---

## 10. What Icon System Explicitly Avoids

- Chat-head / messenger-style avatar icons as the primary Bubble representation
- Overly playful or mascot-driven icons for core speech controls
- Dense multi-part icons that fail at small sizes
- Custom abstract symbols for Play / Pause / Resume / Replay
- Brand-heavy or logo-centric Bubble treatment
- Icons that imply permanent listening or always-on assistant behavior
- Icon styles that only work in one theme

---

## 11. Future Actions (Not Locked)

When Features Menu actions are specified later, candidate metaphors may include:

- Translate + Speak → language / transfer metaphor
- Summarize + Speak → summary / condense metaphor
- Explain + Speak → info / explain metaphor
- OCR + Speak → scan / text recognition metaphor

These are **placeholders only**. Final icons for future features will be defined when those features enter the documentation pipeline. Do not implement them yet.

---

## 12. Relationship to Other Documents

| Document | Responsibility |
|----------|----------------|
| `APP_DESIGN_LANGUAGE.md` | Overall visual philosophy (LOCKED) |
| `COLOR_THEME.md` | Color tokens & state colors (LOCKED) |
| `ICON_GUIDELINE.md` (this file) | Icon style, core set, usage rules |
| `COMPONENT_LIBRARY.md` | Sizes, variants, component-level application |
| `docs/UX/SMART_BUBBLE_UX_SPEC.md` | Bubble interaction & visual states |
| `docs/FEATURES/SMART_BUBBLE.md` | Feature behavior |

---

## 13. Agent Guidance

When specifying or implementing UI:

1. Prefer standard media control metaphors for Speak / Pause / Resume / Replay.
2. Keep Bubble icons minimal and high-contrast.
3. Pair icons with semantic state colors; do not rely on color alone.
4. Do not introduce decorative or mascot icons for core actions.
5. Defer exact asset files and dp sizes to `COMPONENT_LIBRARY.md` / implementation.
6. Do not invent icons for future AI actions until those features are documented and approved.

---

## 14. Status & Next Steps

**Status:** LOCKED

After this document is locked:

→ `COMPONENT_LIBRARY.md` (DOC-005)

---

**Related documents**

- docs/DESIGN_SYSTEM/APP_DESIGN_LANGUAGE.md (LOCKED)
- docs/DESIGN_SYSTEM/COLOR_THEME.md (LOCKED)
- docs/DESIGN_SYSTEM/COMPONENT_LIBRARY.md (next)
- AI_CONTEXT.md
- docs/PROJECT_STATE.md
- docs/TASK_QUEUE.md

---

## App launcher / branding — TECHNICAL SOURCE OF TRUTH

**Status:** Approved (v5 device-tested on Xiaomi)  
**Scope:** Product launcher + Play Store artwork only (not in-app UI action icons above)  
**Implementation frozen:** Do not regenerate or “improve” icons without Product Owner request.

This section is the **primary technical source of truth** for SeeLess product icon integration. Future AI agents must follow it before touching any icon file.

---

### Three distinct icon layers (do not conflate)

| Layer | Location | Role |
|-------|----------|------|
| **A. Visual Master** | `assets/icon/` | Approved artwork. **Immutable.** |
| **B. Play Store** | `marketing/play-store/icon/` | Distribution / listing asset |
| **C. Android runtime** | `android/app/src/main/res/mipmap-*` | Launcher resources (adaptive + legacy) |

**Not every PNG under `mipmap-*` is a master.** Adaptive foreground is a **derived** representation.

#### A. Visual Master Assets (immutable)

```text
assets/icon/
├── SeelessAI-ICON-base-1024.png   ← primary visual master (1024×1024)
└── SeelessAI-ICON-base-512.png    ← approved 512 master / Play candidate
```

Rules:

1. **1024** = primary visual master; **512** = approved companion master.
2. Artwork = purple rounded-square icon; **transparent outer corners are intentional**.
3. Any earlier **white square** in Gemini presentation/mockups was **not** part of the artwork — never reintroduce white plate.
4. **Do not** redraw, recolor, redesign, add shadows, crop, or overwrite masters after resize.
5. Masters are the visual source of truth; Android adaptive FG is **not** the master.

#### B. Play Store asset

```text
marketing/play-store/icon/play-store-icon.png
```

- Current file is **identical** to the approved 512 master (byte-verified at integration).
- Marketing/distribution only — **not** an Adaptive Icon foreground.
- Do not confuse with `ic_launcher_foreground.png`.

#### C. Android runtime launcher resources

```text
android/app/src/main/
├── AndroidManifest.xml
└── res/
    ├── mipmap-anydpi-v26/
    │   ├── ic_launcher.xml
    │   └── ic_launcher_round.xml
    ├── mipmap-{mdpi,hdpi,xhdpi,xxhdpi,xxxhdpi}/
    │   ├── ic_launcher.png              ← legacy / fallback = FULL master
    │   ├── ic_launcher_round.png        ← legacy / fallback = FULL master
    │   └── ic_launcher_foreground.png   ← adaptive FG = DERIVED inset
    └── values/colors.xml                ← ic_launcher_background
```

---

### Adaptive Icon (API 26+)

**Composition** (`mipmap-anydpi-v26/ic_launcher.xml` and `_round`):

- **Background:** `@color/ic_launcher_background` → **`#7024C7`** (opaque brand purple; **not** white)
- **Foreground:** `@mipmap/ic_launcher_foreground`

Foreground is **not** a Visual Master. It is a **mechanically derived** adaptive representation.

#### v5 approved adaptive foreground construction

| Parameter | Value |
|-----------|--------|
| Source | `SeelessAI-ICON-base-1024.png` only |
| Method | Proportional scale + **center**; transparent padding; **no** redraw/recolor/white/shadow |
| Content size | ≈ `canvas × (66/108)` ≈ **61.1%** of adaptive canvas |
| Canvases | mdpi 108 · hdpi 162 · xhdpi 216 · xxhdpi 324 · xxxhdpi 432 |

**Note on 66/108:** This is the **approved SeeLess v5 construction** validated on the target Xiaomi device. It aligns with Android’s documented safe-zone guidance but is **not** a universal law for every future artwork. New geometry may need inspection before blindly reusing the ratio.

OEM masks differ; **pixel-identical** appearance on every launcher is **not** guaranteed.

---

### Legacy / fallback icons

| File | Role |
|------|------|
| `ic_launcher.png` | Full approved master at density size |
| `ic_launcher_round.png` | Same full-master content (current project) |

Density sizes: mdpi 48 · hdpi 72 · xhdpi 96 · xxhdpi 144 · xxxhdpi 192

**Never** replace legacy full-master PNGs with the **inset** adaptive foreground.

---

### Manifest

```xml
android:icon="@mipmap/ic_launcher"
android:roundIcon="@mipmap/ic_launcher_round"
```

Do not casually change these during icon work. Adaptive vs legacy selection is handled by Android resource configuration (`anydpi-v26` vs density mipmaps).

---

### Historical failure: v4

**What went wrong (technical representation, not artwork):**

In v4, the **full** approved rounded-square master was used **full-bleed** as Adaptive Icon foreground.

XML was valid, but on the tested launcher/device this produced:

- zoom / crop appearance  
- incorrect framing  
- **double-mask** (artwork already rounded + OEM mask)  
- unwanted purple / background plate behavior  

**Do not “fix” this by redesigning or altering the master.** Fix the **derived adaptive representation**, not the Visual Master.

---

### v5 approved solution (device-tested)

| Item | State |
|------|--------|
| Visual masters 512 / 1024 | Unchanged (immutable) |
| Play Store 512 | = approved 512 master |
| Legacy `ic_launcher` / `_round` | Full master at density sizes |
| Adaptive foreground | Derived inset from 1024 master (v5 method) |
| Adaptive background | `#7024C7` |
| Adaptive XML | background + foreground layers |
| White plate | None |
| Xiaomi device test | **PASS** — launcher icon confirmed to match approved base design |

Do **not** claim broader OEM compatibility than tested.

---

### Future icon replacement procedure

Agents **must** follow this sequence:

```text
NEW ICON
   │
   ▼
Place approved 1024 + 512 masters under assets/icon/
   │
   ▼
Verify dimensions / RGBA / transparency / no white plate
   │
   ▼
DO NOT MODIFY MASTERS after approval
   │
   ├──────────────────┐
   ▼                  ▼
Play Store         Android resources
(copy/update 512)         │
                 ┌────────┴────────┐
                 ▼                 ▼
            API 26+            Legacy
                 │                 │
                 ▼                 ▼
          Adaptive XML      ic_launcher.png
                 │           ic_launcher_round.png
                 ▼           (FULL master densities)
          Derived inset FG
                 +
          Brand BG color
                 │
                 ▼
              Build
                 │
                 ▼
        Real device test
                 │
                 ▼
            Checkpoint ZIP
```

**Steps (detail):**

1. **Receive masters** — place under `assets/icon/`; do not touch Android resources first.  
2. **Validate masters** — size, RGBA, transparency, no white plate/border/shadow.  
3. **Play Store** — update `marketing/play-store/icon/play-store-icon.png` from approved 512; verify match.  
4. **Legacy** — generate density `ic_launcher.png` / `_round.png` from **full** master (not inset FG).  
5. **Adaptive FG** — mechanical centered inset from **1024** master; start from v5 method; re-validate if geometry differs.  
6. **Background** — update `ic_launcher_background` only if new art requires it; current approved = `#7024C7`.  
7. **XML** — keep `mipmap-anydpi-v26` adaptive composition; do not replace with flat-PNG workaround.  
8. **Validate** — static checks + APK build if available + **real device** (no zoom/crop/double-mask/white plate; centered; faithful to master). Never claim `DEVICE_TEST PASS` without device evidence.  
9. **Docs** — update this file, `STRUCTURE_MAP.md`, `PROJECT_STATE.md`, `CHANGELOG.md` with **actual** implementation.  
10. **Checkpoint** — new independent ZIP; never overwrite prior checkpoints; upload + verify before next task.

---

### AI agent safety — Do Not Repeat v4

1. 1024/512 masters are **artwork**, not adaptive FG templates.  
2. Do **not** automatically use a full rounded-square master **full-bleed** as adaptive foreground.  
3. Adaptive FG and legacy launcher PNGs are **different** technical representations.  
4. White presentation background is **not** part of the artwork.  
5. Do not redesign the icon to compensate for launcher masking.  
6. Do not change the master merely because OEM masks differ.  
7. Decide first: artwork problem vs adaptive **resource construction** problem.  
8. Preserve masters while experimenting with derived runtime assets.  
9. Never claim device compatibility from static XML alone.  
10. Do not make unrelated app changes during icon integration.

---

### Relationship (launcher)

| Document | Role |
|----------|------|
| **This section of `ICON_GUIDELINE.md`** | Technical SOT for launcher / Play Store / adaptive rules |
| `STRUCTURE_MAP.md` | Tree map of icon paths |
| `PROJECT_STATE.md` | Current frozen icon state |
| `CHANGELOG.md` | v4 failure / v5 solution / doc hardening history |

#### Current approved master content (Icon2-v1)

As of checkpoint **Icon2-v1**, the Visual Master files above hold the **ICON2** approved artwork.
Drive source filenames were `SeelessAI-ICON2-base-512.png` / `SeelessAI-ICON2-base-1024.png`; project keeps stable runtime names (`SeelessAI-ICON-base-*`) with ICON2 **contents**.
Adaptive construction remains v5 (inset FG + `#7024C7` background). Do not use full-bleed master as adaptive FG.
