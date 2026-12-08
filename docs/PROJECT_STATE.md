# PROJECT_STATE.md

**Last Updated:** 2026-12-09
**Documentation checkpoint:** `0.9.12-FreePlan-Stable-Release-OK-Icon2-v1`
**Agent entry:** `docs/AGENT_HANDOFF.md`
**Architecture SOT:** `docs/ARCHITECTURE.md` (detailed, source-aligned; long-form narrative kept as ARCHITECTURE-old-chatGPT-initial.md (source-aligned))

---

## In-progress branch work (not on main)

**Fast Read (RSVP)** — merged to main (PR #1, `7b3c9dd`, 2026-12-01;
Tests #41 + Build #42 green on main; pre-release `v0.9.12-preview-1`
published). **Lite improvements** — in progress on branch
`feature/lite-overlay-improvements` (settings panel, tap-to-line, pinch
zoom, speaker fix, menu fix, auto-tuck); **round #2** — in progress on
the same branch (10 commits: continuous swipe font, pinch in Basic,
around-text while playing, Lite speech chaining, shared settings store +
default WPM 236 + shared Reader speaker, speed chip→slider, English
strings, Read Full / Read Lite names, icon top buttons, menu-close tuck,
system Back exits Lite, Read Full gear, shorter bubble labels);
**round #4** — in progress on the same branch (speak-skip fix:
utteranceId fencing + retry phrase once then step one phrase + one voice
both ways; four styles Focus 1/2 + Basic 1/2 with word tap + long-press
system menu; horizontal-drag scrub with process bar);
**round #5** — in progress on the same branch (scrub direction
reversed: drag right = forward; Focus 1 playing around-text 3 lines;
Focus 1 paused around-text is the whole document + vertical drag on the
centred chunk resizes the font; Focus 2 long-press system menu fixed —
tap detector no longer consumes the press; Tests #74 + Build #75 green
on `adeae36`);
**round #6** — in progress on the same branch ("Focus font size" +
"Context size" slider, Mac % of focus, default 40%; showContext default
on; Focus 1 paused keeps the focus line centred while scrubbing; Lite
topbar open-main-app button (opens the main app straight to the Read tab); custom selection menus — icons only in
both, Select All in both, ⋮ → Share / Search the web (icon + text)
in both — the system menu never appears: overlay window has no DecorView,
Compose's toolbar has no Translate; celebration on finish — Full:
congratulations + hand-drawn Canvas confetti + 6-platform share row, Lite:
congratulations + confetti ~3 s then exit, real word count + elapsed
time);
**round C (own selection, 2026-12-03)** — same branch: the drag-select
copy-readback died 18/18 on device and round-B logging disproved the
dispose theory, so the reader owns selection now (long-press + drag
tracked in `WordSelectableText`, text captured while alive; no
`SelectionContainer`, no clipboard readback); the temporary
`SeeLessSelect` logs are removed.
**Dictionary links, commit 1 (Custom Tab, 2026-12-03)** — same branch:
a row of Oxford / Cambridge / Google / YouGlish / Cambridge Vi (copied
verbatim from the Mac repo's `DictionaryLink.swift` defaults) appears
when the user selects text, in Full (next to the share area) and Lite
(above the controls); lookup word = the selected word, multi-word →
first word; hidden while the celebration shows. Tapping a link opens a
Chrome Custom Tab (`androidx.browser:browser:1.10.0`, fallback default
browser); Settings has a "Mở từ điển bằng" chooser (Custom Tab /
WebView, persisted, default Custom Tab) — WebView is a separate
commit 2. URL building is unit-tested; opening a Custom Tab is
live-test only.
CI on the first round #6 push (head `56e5a35`) went red — Tests #81 +
Build #82, both at the compile step: the injectable wall-clock param
was named `clock`, colliding with the existing `CoroutineTicker`
property of the same name (`ReaderViewModel.kt`). Fixed by renaming
the param to `wallClock` (`293f5c2`, remote `8a2a133`); a second fix
in the same round moved the menu host's `remember` calls before its
hidden early return, so the hook count no longer changes between
compositions (`3717be3`, remote `3cb5fc6`). The re-check on the new
head is ALSO red — Tests #83 + Build #84, both at step 8, no test
results, and the API annotations carry no error text; the real error
is only visible in the job log (needs a live browser read). All round
#6 main source was re-read line by line after the fix and no second
compile error was found by inspection; a local Gradle build is not
possible in this sandbox (direct TCP is denied, so the Gradle daemon
cannot talk to its client).
spec + step progress →
`docs/FEATURES/FAST_READ.md`; queue → `docs/TASK_QUEUE.md` (Fast Read
section). CI runs on the branch; nothing in this section is merged or
device-tested yet.

**Docs work on branch `feature/dictionary-custom-tab` (2026-12-07 – 2026-12-09, docs-only, no code):** three research reports pushed 2026-12-07 (`71bcafd0` — dictionary APK report, T2S 75-feature inventory, autoswitch research; `1018d000` trims the dictionary report to the APK + SeeLess menu and points to the Mac doc for the TransPeek in-panel plan); T2S plan items added 2026-12-09 (`36b507eb` — `FEAT-T2S-READ-FROM-WORD` + `PLAN-T2S-PORT-LIST`, awaiting Manh's T2S re-test); OCR screen translate row extended with Xiaomi scroll findings + Pro note (`38323c7c`); Circle to Search added as a new row (`b190f6e7`, `283b5ef7` — same overlay screen as `FEAT-OCR-SCREEN`); `MASTER_PLAN.md` updated to v0.7 with a "Status by feature" section (`241ec18b`). Branch pre-release rule (2026-12-04): green `feature/**` builds publish their own pre-release. Baseline Build #131 confirmation (green + Manh live test) is still **unverified** — do not claim it confirmed. Round #6 CI (Tests #83 + Build #84 red at last check) is also unverified since.

---

## Current baseline

| Field | Value |
|-------|--------|
| **versionName** | `0.9.12 (Build N)` — computed per CI build from `GITHUB_RUN_NUMBER` (local builds: `0.9.12 (Build local)`) |
| **versionCode** | `GITHUB_RUN_NUMBER` per CI build (local builds: `40`) |
| **Baseline** | **Build #131 state** — branch `feature/lite-overlay-improvements` at `a6303537` (+ docs `b6bd8a49`): all round #6 + follow-up work, both 5 s timers at 6 s, panel UI frozen. Supersedes the 2026-12-02 baseline (main `a92b9d5` / build 62). |
| **Baseline status** | CI running (check ~12:50, 2026-12-03); live test pending — the baseline is CONFIRMED once Build #131 is green + Manh live-tests it. |
| **Role** | Stable **product source** baseline for release preparation |
| **UX/UI color baseline** | **HomeUX-PureDark** (extends Homecolors.zip; do not overwrite Homecolors) |
| **Google Play published** | **NO** |
| **Investigation workspace** | Isolated (`SMART_BUBBLE_REGRESSION_INVESTIGATION/`) — not product SOT |

### Gates (do not collapse)

| Gate | Status |
|------|--------|
| SOURCE | PASS (static + docs aligned this checkpoint) |
| PREBUILD | ENV_UNAVAILABLE |
| APK_BUILD | NOT_RUN at docs checkpoint |
| DEVICE_TEST | NOT_STARTED at docs checkpoint |

Stable source baseline ≠ APK verified ≠ device-tested ≠ Play Store live.

**Baseline rules (Manh 2026-12-03):** (1) every new feature added on top of the baseline is recorded in full in the docs (CHANGELOG + spec docs) in the same round; (2) later work — dictionary, WebView, … — goes on a NEW branch off the baseline, not on `feature/lite-overlay-improvements`. The dictionary Custom Tab commit (`44d30e4`, parked on local branch `dict-custom-tab`) moves to the new branch after the #131 `-saved` preview.

---

## What is implemented (Free Plan core)

- Focused clipboard capture via `ClipboardCaptureActivity`
- Share / ProcessText capture entry
- `LatestClipboardSnapshot` + `ActiveText` separation
- AutoSpeak **best-effort** (same focused pipeline when events fire)
- Smart Sidebar overlay (edge dock, hit padding, expand menu)
- Android system TTS providers + ranking / Auto engine
- Long-text `TtsTextChunker`
- PlaybackController + MediaSession Play/Pause/Stop
- Voices / rate / pitch / volume prefs; Experiment OFF clears manual voices
- Official themes: **Light / Dark / Pure Dark** (System follows OS Light/Dark)
- Pure Dark = Dark surfaces + page background **#000000** only (Main + Plan)
- Permission attention panel: Light uses same fill/text as Dark (`tertiaryContainer`); Enable button locked to primary/onPrimary
- Plan visual hierarchy: Free neutral; Plus + Pro highlighted (not entitlement logic)
- Home Discover explains long-press → Expand Features Menu (contract unchanged)
- Speak tab marked as testing/debugging surface (not primary workflow)
- Settings Privacy + About & Support expandable cards
- Voices: official TTS engine **download links** (help only; not provider registry)
- **Minimum runtime:** Smart Bubble overlay permission + usable TTS engine; Google TTS (`com.google.android.tts`) is the supported default install path; Home shows install panel only when package is missing
- Provider UI labels for installed apps: PackageManager localized label (identity ≠ display name)
- Bottom content safe spacing above floating nav on all main tabs
- DEV entitlement foundation (not Play Billing)
- **Approved app launcher icon** integrated; **v5** adaptive FG = derived inset (safe zone ~66/108) from master 1024; masters immutable (`@mipmap/ic_launcher` / adaptive); masters in `assets/icon/` (do not redesign)
- Master Active ON/OFF gate

## Intentionally not implemented / foundation only

- Google Play Billing (Plan UI is presentation + DEV gates)
- Seek in system playback capsule
- Guaranteed background clipboard interception
- Accessibility as clipboard reader
- Cloud TTS production path
- Translate / Summarize (menu slots may show; incomplete)
- Idle 8-minute auto-hide (**removed 2026-12-01**, Manh decision: auto-hide fights app behavior)
- History / Saved Text library

## Known platform limitations

- OEM/Android may not deliver `OnPrimaryClipChanged` while SeeLess is background
- Overlay coordinate space: use maximum/real metrics (DockRestore)
- Without `FLAG_LAYOUT_NO_LIMITS`, half-retract uses **width shrink**, not negative X
- Translate popup is a dialog-themed normal Activity: it opens UNDER the `TYPE_APPLICATION_OVERLAY` Lite panel, so Translate must hide the panel; the panel returns only by timer (6 s) + bubble tap — Android gives no signal for when the user closes the popup (trampoline rejected as fragile across Android versions/OEMs). The 6 s is a heuristic, not a guarantee (see READER_SPEC).

## Architecture locks (do not regress)

- DockRestore + `HIT_PADDING_DP=28` + no `FLAG_LAYOUT_NO_LIMITS`
- Bubble tap = Capture+Speak (not Pause/Resume)
- Expand menu order locked
- Experiment OFF clears manual voice selection
- Provider apps own voice management
- Source-first: conflicts → update docs, not silent source “to match old docs”
- Panel UI frozen as of 2026-12-03 (Build #131 state, Manh): no further UI tweaks — update only when a new feature is added.

## Next phase

**Release preparation / Play Store readiness** — not feature redesign loops.  
Allowed: release blockers, policy, critical a11y, real bugs, store requirements.  

Queue: `docs/TASK_QUEUE.md` · New agent start: `docs/AGENT_HANDOFF.md`

---

## Prior version lineage (historical)

- 0.9.11-minor-fix-ver1…ver3 — dock, theme, expand lock  
- 0.9.11-dev — UI evolution, Voices, DEV paid toggle  
- 0.8.4 M1 focused capture DONE  
- 0.9.x M2 Simple AutoSpeak exploration  

Detail belongs in CHANGELOG / SMART_BUBBLE_EVOLUTION — not duplicated here.

## App launcher icon (current)

| Item | State |
|------|--------|
| Architecture | **v5** adaptive construction (inset FG, not full-bleed) |
| Artwork content | **ICON2** (Icon2-v1) — master **filenames** unchanged |
| Visual masters | `assets/icon/SeelessAI-ICON-base-{1024,512}.png` |
| Play Store | `marketing/play-store/icon/play-store-icon.png` = current 512 master |
| Adaptive FG | Derived inset from 1024 master (≈ 66/108); transparent pad |
| Adaptive BG | `#7024C7` |
| Legacy mipmaps | Full master densities |
| Docs SOT | `docs/DESIGN_SYSTEM/ICON_GUIDELINE.md` + CHANGELOG Icon2-v1 |
| Further icon changes | Only with PO-approved new artwork; never full-bleed master as adaptive FG |

Do not claim universal OEM launcher parity. Do not regenerate icons without PO approval.

## Theme contract (v7)

| Mode | Behavior |
|------|----------|
| System / Light / Dark / Pure Dark | User-facing themes only |
| Pure Dark | Dark roles + background **#000000** |
| **Custom Background** | **DEV only** — Dark + custom `#RRGGBB` background; not a 5th theme; ignored on Light & Pure Dark |

Canonical Google TTS UI name: **Google Text-to-Speech** (Quick Start + Home requirement card).
