# TASK_QUEUE.md

**Updated:** 2026-12-04
**Baseline:** `0.9.12-FreePlan-Stable-Release-OK` · versionCode **40**
**Checkpoint:** `0.9.12-FreePlan-Stable-Release-OK-Icon2-v1`

Executable work only. Status of product reality → `PROJECT_STATE.md`. History → `CHANGELOG.md`.

> **PR-time — version workflow (2026-12-03):** `versionName` in `app/build.gradle.kts` is computed now ("0.9.12 (Build N)"), so when this branch syncs/merges to main, main's workflow step "Read short version" must grep `appVersionName` instead of `versionName =` (its sed needs a quoted X.Y.Z) — otherwise its guard fails and no pre-release publishes.

---

## Open — Fast Read (RSVP) — merged to main (PR #1, `7b3c9dd`); improvements on branch `feature/lite-overlay-improvements`

Spec + progress → `docs/FEATURES/FAST_READ.md`. One commit per step; CI runs
on the branch (see `docs/GIT-CI-BUILD-SETUP.md` §2).

| ID | Task | Notes |
|----|------|--------|
| RSVP-CORE | `:reader` module + `RsvpEngine` (tokenizer, slides/phrases/lines/sentences, delay, ORP) + `TokenIndexMap` | Step 2 — done on branch. Pure Kotlin, no Android APIs. |
| RSVP-ENGINE | `WordPlayer` + clock/speaker contracts + WPM timer driver + `SpeechProvider` speaker adapter | Step 3 — done on branch. |
| RSVP-PROVIDER | Forward `TextToSpeech.onRangeStart` in `AndroidTtsSpeechProvider` | Step 4 — done on branch. Enables word sync when the engine fires it. |
| RSVP-SETTINGS | `bubbleMode` pref (`speak`/`fast_read`) + Settings control (Core toggles card) | Step 5 — done on branch. One shared setting with the bubble menu toggle. |
| RSVP-LITE | `ReaderViewModel` + Lite overlay panel (topbar/bottom bar, 2 styles, gestures) | Step 6 — done on branch. Panel launch from bubble is step 9 (done). |
| RSVP-READ-TAB | Read tab (bottom bar, left of Speak) + `ReadScreen` Full reader | Step 7 — done on branch. Explicit tab mapping (see `SeeLessAppRoot` `else` trap). |
| RSVP-TESTS | Unit tests for `:reader` (tokenizer, TokenIndexMap, RsvpEngine, WordPlayer) | Step 8 — done on branch. `WordPlayer` impl renamed to `DefaultWordPlayer` (it redeclared the interface; Tests #17 / Build #18 red). CI is the only build check (no Android SDK on this machine). |
| RSVP-BUBBLE | Bubble wiring: tap-mode branch + expand-menu toggle row (first row, 2s dismiss) + Lite launch | Step 9 — done on branch (needs rebase onto new main + CI green). |
| RSVP-TAP-READ | Tap-to-read auto-play + inverted Capture menu row (Manh 2026-12-01) | Tap in Fast Read mode opens Lite and reads aloud at once; menu Capture row does the opposite of the tap mode (label names the action). `show(..., autoPlay)` only on the bubble path; Read tab stays paused. |
| LITE-SPEAKER | Lite speaker silent → lazy provider resolution at speak time | Done on branch (fix). |
| LITE-TAP-LINE | Tap selects a line (highlight + orange bar), play from its first word | Done on branch. |
| LITE-GESTURES | Unified centre gestures: pinch zoom (playing + paused, both styles), swipe font continuous (same path as pinch; was 8sp step) | Done on branch (round #2). |
| LITE-SETTINGS | Settings-only panel (gear) + around-text toggle; English strings; panel shared with Read Full (public `ReaderSettingsPanel`) | Done on branch (round #2). No translate panel (no backend). |
| LITE-MENU | Capture row label + action follow mode toggle at once; shorter labels "Use Bubble For:" / "Speak From Clipboard" / "Read From Clipboard" | Done on branch (round #2). |
| LITE-TUCK | Sidebar auto-tuck after 4s without touch (tuck, not hide); menu close (incl. outside tap / bubble tap) schedules the 4s tuck | Done on branch (round #2). |
| LITE-TUCK-3S | Sidebar auto-tuck 4s → 3s (tuck, not hide); log + KDoc + docs updated | Done on branch (round #3). |
| LITE-DARK-FULL | Read tab (Full only) explicit theme colors: RSVP Focus texts + icons readable in dark mode (no Surface ancestor → default black); Lite untouched | Done on branch (round #3). |
| LITE-SPEAKER-STORED | Bubble tap no longer forces speaker on (`startReadingAloud` dropped `setSpeechEnabled(true)`); Lite auto-plays honoring the stored speaker value (OFF = silent WPM pacing) | Done on branch (round #3). Speak path untouched. |
| LITE-ACTIVE-TOP | Read tab Active text moved into the top row, 1 line + ellipsis; no "ActiveText: " prefix, no manual 80-char cut | Done on branch (round #3). |
| LITE-STYLE-SPEAKER | Style switch no longer mutes the speaker (`setStyle` dropped `setSpeechEnabled(false)`) | Done on branch (round #3). |
| LITE-FONT-72 | Font size max 48sp → 72sp (clamp + settings slider; min 14sp, default 28sp; pinch/swipe clamp through the same `setFontSizeSp`) | Done on branch (round #3). |
| LITE-SPEAK-SKIP | Basic skipped whole sentences on speak failure (timer fallback advanced a whole line); stale onStop/onError misattributed to the new utterance | Fixed on branch (round #4): callbacks fenced by utteranceId; failed phrase retried once, then step exactly one phrase (never a line); old fallback test updated to the new behavior. Pushed (remote 75fa5d5 + test fix 502ae2c); Tests #68 green, Build #69 green. |
| LITE-ONE-VOICE-BOTH | One voice only worked reader→Speak; Speak start flushed the reader's audio and it fell back to its timer | Fixed on branch (round #4): Speak starting pauses the reader (`SeeLessApp.pauseReaders()` — Lite + Read tab). |
| LITE-STYLES-4 | Two reading styles (RSVP Focus / Basic Reading) | Four styles on branch (round #4): Focus 1 (paused like playing, around-text fully), Focus 2 (old RSVP Focus renamed, around 3 lines, word tap), Basic 1 (old Basic renamed, line tap), Basic 2 (word tap). Default Focus 2; display label Focus, RSVP stays the engine name. |
| LITE-WORD-TAP | Tap only selected lines; no word-level selection or system menu | Done on branch (round #4): tap a word selects it (Basic 2, Focus 2 paused); long-press opens the app's own menu (round #6 custom TextToolbar). Round C (2026-12-03): the selection itself is the reader's own — long-press + drag tracked in `WordSelectableText`, text captured while alive; no `SelectionContainer` (the Compose copy-readback died 18/18 on device). |
| LITE-SCRUB | Horizontal swipe jumped sentences; no scrub | Done on branch (round #4): horizontal drag scrubs in all styles (Focus ~1 word/10px, Basic 1 line/50dp), voice pauses during the drag, process bar replaces the controls, release resumes only if it was playing; sentence-jump swipe gone. |
| LITE-SCRUB-DIRECTION | Scrub direction felt backwards (drag left = forward) — live test Build #70 | Fixed on branch (round #5): direction reversed — drag right = forward, drag left = back; stepping extracted as pure `scrubSteps` + `ScrubStepsTest` asserting the new direction. Pushed (remote 88633d8); Tests #74 + Build #75 green (`adeae36`). |
| LITE-FOCUS1-AROUND | Focus 1 paused showed 4–5 lines of around-text despite `aroundMaxLines = null` | Fixed on branch (round #5): the real cap was `take(20)` words each side in `FocusWithContext`; paused Focus 1 now shows the whole document around the slide (`aroundWordLimit = null` + full-document context). Playing around-text 2 → 3 lines. Pushed (remote cf98b6e + 3 lines af90771); Tests #74 + Build #75 green (`adeae36`). |
| LITE-FOCUS1-FONT-SWIPE | No vertical font swipe while paused in Focus 1 | Fixed on branch (round #5): a vertical drag starting on the centred chunk resizes the font (chunk reports its Y range; the loop takes the drag before the axis locks); a drag starting on the around-text scrolls it. Pushed (remote eadedf8); Tests #74 + Build #75 green (`adeae36`). |
| LITE-FOCUS2-MENU | Focus 2 long-press showed the selection handles but the system menu never appeared (no Google Translate) | Round #5 fix was at the wrong layer (detector no longer consumes — correct, but the system menu never appears at all). Root cause traced 2026-12-02 (real code + AOSP/Compose source): the Lite overlay window has no `DecorView`, so `ViewRootImpl.startActionModeForChild()` always returns null; Compose's toolbar only wires Copy/Paste/Cut/Select All and never receives the text. Fixed on branch (round #6): the app draws its own menu via a custom `TextToolbar` — Lite: Translate + Copy icons; Full: Translate + Copy + ⋮ → Share / Search the web; no Select All anywhere. Tests + Build pending at docs time. |
| LITE-CONTEXT-SIZE | Around-text size was focus−8sp (min 12sp), no Mac-style % control | Done on branch (round #6): "Focus font size" (renamed) + new "Context size" slider — around-text as a % of focus, Mac options 25/30/35/40/50/60/75/100, default 40% (`contextSizeRatio` in `ReaderSettings` + store + setter; `aroundFontSizeSp` keeps the 12sp floor). Tests + Build pending at docs time. |
| LITE-SHOW-CONTEXT | Around-text hidden by default | Done on branch (round #6): `showContext` default false → true (in-memory store, applies on every launch). |
| LITE-FOCUS1-CENTER | Focus 1 paused: the focus line drifted off-centre while scrubbing | Done on branch (round #6): the `FocusWithContext` column scrolls to follow the chunk as the word changes (`focusCenterScrollTarget` pure + `FocusCenterScrollTest`). Tests + Build pending at docs time. |
| LITE-OPEN-APP | No shortcut from the Lite panel to the main app | Done on branch (round #6): topbar button left of the Settings gear opens the main app + closes Lite (same launch pattern as the sidebar's `onOpenMainApp`). |
| LITE-CELEBRATION | Reading finished with no acknowledgement (Lite hid at once, Full did nothing) | Done on branch (round #6): Full shows congratulations + hand-drawn Canvas confetti + 6-platform share row above the progress bar; Lite shows congratulations + confetti ~3 s, then exits (bubble stays). Real word count + elapsed time (`ReaderViewModel` clock, `ReaderCelebration.kt` pure text/URLs + tests). Hand-drawn Canvas burst (`CelebrationAnimation`): gold stars ~15%, streamers ~18%, circles/rects, 3 s, gravity + fade — Lottie dropped 2026-12-03 (confirmed CI trigger, Builds #83/#84/#93). Tests + Build pending at docs time. |
| LITE-CELEBRATION-PLURAL | Celebration/share text said "1 minutes, 30 seconds" for a 1-minute read | Fixed on branch (round #6 follow-up, Build #90): `elapsedNaturalText` singularizes 1 in minutes and seconds ("1 minute, 1 second"); `completionText` now delegates to it (same fix, single source of truth). |
| LITE-AROUND-PLAY | Around-text shows while playing in Focus (≤20 words above/below the chunk) | Done on branch (round #2). |
| LITE-CHAIN | Lite chains past the first phrase (`speechStarting` once per play session; `onStop` forwarded) | Done on branch (round #2). In-app was already correct. |
| LITE-SPEED-SHARED | One shared speed (default 236 WPM) + chip→slider in control row (live number, commit on release); Play/Style swapped | Done on branch (round #2). |
| LITE-SPEAKER-SHARED | Reader speaker on/off shared Lite + Full (not Speak) | Done on branch (round #2). |
| LITE-NAMES | Read Full / Read Lite names; icon-only top buttons in Read tab | Done on branch (round #2). |
| LITE-BACK | System Back exits Lite like X (focusable window + key listener); Home NOT done (no reliable signal) | Done on branch (round #2, Back only). |
| LITE-FULL-GEAR | Read Full gear opens the shared settings panel | Done on branch (round #2). |
| LITE-BUBBLE-CONCEPT | Smart Bubble two positions (concept, docs only): edge sidebar now; free bubble later (drag off the edge → free; drag to the edge → sidebar) | Docs only, recorded in `docs/FEATURES/SMART_BUBBLE.md` / `SMART_SIDEBAR.md`. No code. |
| RSVP-COMBINE | `ReaderViewModel` combine: nested (4 player flows into `PlayerState` + 3-flow outer) — coroutines 1.9.0 has no 6-flow overload (max 5) | Fix pushed on branch; `Build` #22 GREEN, `Build` #23 GREEN (artifact `SeeLess-Android-23-branch`). `Tests` #22 red on 11 `WordPlayerTest` failures — the `backgroundScope` fix was wrong (player jobs never ran there); reverted to the test scope + player `close()`, awaiting CI. |
| LITE-SCROLL-DRAG-SELECT | Multi-word drag-select in the middle of the Lite scroll panel does not work (scroll eats the drag; works at top/bottom edges; single-word select works everywhere) | Manh 2026-12-03: leave it, handle later. Deferred. |
| RSVP-LITE-CRASH | Lite overlay crash on open: `ViewTreeLifecycleOwner not found from ComposeView` (logcat, 5 identical crashes 2026-12-01) | Fix pushed on branch: `OverlayLifecycleOwner` attached to the `ComposeView` before `addView`, torn down in `hide()`; bubble overlays are plain Views, unaffected. First push red: Tests #25 + Build #26 failed (exit 1) — `OverlayLifecycleOwner` declared `viewModelStore` twice (private backing property + override), a compile error; corrected to a single `override val viewModelStore`, but Tests #26 + Build #27 still red (exit 1) — `:app:compileDebugKotlin`: `Unresolved reference` for `ViewTreeLifecycleOwner` / `ViewTreeViewModelStoreOwner` / `ViewTreeSavedStateRegistryOwner` (log read via live browser). Root cause: the transitive copies are not on `:app`'s compile classpath. Fix: `:app` now declares `lifecycle-runtime` / `lifecycle-viewmodel` (2.8.7) + `savedstate` (1.2.1) directly; awaiting CI. Correction 3: Tests #27 + Build #28 still red with the same 6 errors — root cause corrected: the plain `lifecycle-runtime` / `lifecycle-viewmodel` 2.8.7 artifacts are empty KMP shells (AAR has no classes; the classes live in `lifecycle-runtime-android` / `lifecycle-viewmodel-android`, verified on Google Maven), and the `available-at` indirection does not deliver them onto `:app`'s compile classpath here. Fix: `:app` now depends on the `-android` artifacts directly; `savedstate` kept (its AAR does contain the class — its error is still unexplained); awaiting CI. Correction 4: Tests #28 + Build #29 still red with the same 6 errors — static analysis exhausted, so a temporary DIAG-CP hook was added to `android/app/build.gradle.kts` to print the real resolved `:app` `debugCompileClasspath` (lifecycle/savedstate artifacts + total); awaiting next CI run before any further fix. Correction 4b: Tests #29 + Build #30 red at configuration, not compile — `tasks.named("compileDebugKotlin")` ran too early (task does not exist yet at configuration time, `UnknownTaskException`), so no DIAG-CP lines printed; hook now wrapped in `afterEvaluate`, awaiting next CI run. Correction 4c: hook v2 used `resolvedConfiguration` and threw a variant-ambiguity resolution error itself (`Could not resolve all artifacts for configuration ':app:debugCompileClasspath'`, Tests #30, run 46604676942), printing no DIAG-CP lines; hook now uses `incoming.resolutionResult` (module graph only, no file resolution), awaiting next CI run. Correction 5: Tests #31 (run 46606792381) DIAG-CP verdict — graph complete (87 components: lifecycle-runtime/-android, lifecycle-viewmodel/-android, savedstate 1.2.1, lifecycle-common 2.8.7 all present), "missing dependency" theory dead; fault is artifact/variant selection between the resolved graph and the Kotlin compiler classpath. Fix: `dependencySubstitution` in `android/app/build.gradle.kts` maps facade lifecycle-runtime/viewmodel to the `-android` artifacts for every path (direct + transitive); DIAG-CP hook removed in the same commit; awaiting CI. Correction 6: Tests #32 (run 46609658986) + Build #33 (run 46609658969) still red with the same 6 errors — facade theory dead; 4 dependency approaches failed identically, so the cause is not the declarations. Fix: Gradle wrapper 8.9 -> 8.10.2 (newest fitting AGP 8.7.2 + Kotlin 2.0.21; Gradle 9.x needs AGP 9.x + Kotlin 2.2+); AGP/Kotlin/deps untouched; awaiting CI. Correction 7: Tests #33 (run 46611580743) + Build #34 (run 46611580953) still red with the same 6 errors on Gradle 8.10.2 (log-verified) — toolchain theory dead; 5 approaches failed identically. Fix: temporary DIAG-FILES hook in `android/app/build.gradle.kts` prints the real resolved artifact FILES on `:app`'s `debugCompileClasspath` (artifactView with explicit `artifactType` `android-classes-jar` + `jar`, fully try/catch-guarded, plus a zip check for the three `ViewTree*` classes in the lifecycle/savedstate files); hook is temporary, remove in the fix commit; awaiting CI. Correction 8: Tests #34 (run 46616174124) red at script compilation — the first DIAG-FILES hook broke `android/app/build.gradle.kts` itself (`incoming.artifactView` wrong receiver + `ZipFile` used without an import), 5 errors at lines 102–116, nothing printed; hook replaced with the simplest version (`configurations.getByName("debugCompileClasspath").files`, no artifactView/attributes, plus the zip check with a proper `import java.util.zip.ZipFile` at the top), fully try/catch-guarded; awaiting CI. Correction 9: Tests #35 (run 46620794505) — the simple `.files` resolution failed with `Could not resolve all files for configuration ':app:debugCompileClasspath'`, the textbook variant-ambiguity signature per the official Gradle docs (empty KMP facade AAR vs the real `-android` AAR). Hook v3 now resolves through the documented lenient artifact view (`incoming.artifactView { isLenient = true }.files` — Kotlin DSL property; `lenient(true)` is Groovy and would break the script); same zip check, same try/catch guard; awaiting CI. Correction 10: Tests #36 DIAG-FILES v3 verdict — the `-android` artifacts ARE on `:app`'s `debugCompileClasspath` (47 files) and the zip check confirmed all three `ViewTree*` classes ARE in them, yet compile still fails with the same 6 errors; no dependency declaration will fix this (fault is how the Kotlin compiler consumes these KMP artifacts). Fix (workaround, flagged plainly): `LiteReaderOverlayManager` calls the three `ViewTree*.set` methods via reflection (`Class.forName` + 2-parameter `set`, try/catch-guarded and logged), no direct references remain in Kotlin code; runtime is fine (main app uses `ViewTreeLifecycleOwner` normally, classes are in the APK). DIAG-FILES hook removed in the same commit; awaiting CI. Correction 11: Build #38 green (reflection workaround compiled, 6 errors gone) but Tests #37 (run 46625036649) failed on exactly 2 tests, both in `OverlayLifecycleOwnerTest` — the constructor throws because `LifecycleRegistry` enforces the main thread via `Looper`, a stub on plain JVM unit tests. Fix (test-only): `InstantTaskExecutorRule` from `androidx.arch.core:core-testing:2.2.0` (`testImplementation` only); awaiting CI. |

---

## Done (selected recent)

| ID | Item |
|----|------|
| M1 | Focused clipboard capture (0.8.4) — Xiaomi PASS historically |
| M2-SIMPLE | AutoSpeak best-effort path (same focused pipeline) |
| 0.9.12 | Free Plan stable source baseline + UI freeze policy |
| HomeUX-v1…v8 | PureDark themes, Home/Settings/Voices polish, Custom BG DEV UI |
| Icon2-v1 | Launcher artwork ICON2 + adaptive v5 construction |
| DOCS-HANDOFF | Agent handoff doc normalization (this pass) |

---

## Open — release path (priority)

| ID | Task | Notes |
|----|------|--------|
| CI-WORKFLOWS | Push source baseline + `.github/workflows/` (test / build / release) + `docs/GIT-CI-BUILD-SETUP.md` to empty repo; first Tests + Build runs green, debug APK artifact downloadable | Pushed 2026-12-01 (commits `69daaa98` + binaries + `8c7fa89`). CI fix rounds since: setup-android `tools` package (`02854b5`), gradlew exec bit (`f69f633`), TextNormalizerTest compile error (`3dd2969`), IdleReadyTimeout M1-lock test (`cad4df6`), playback Completed fix (`89d1297`). Tests #6 + Build #6 green (`SeeLess-Android-6`) — main green. Next: remove IdleReadyTimeout timer + fix drag-release tuck (run #7). See `docs/GIT-CI-BUILD-SETUP.md` §5–§6. |
| MAC-912 | `cd android && ./gradlew :app:assembleDebug` on **current** tree | APK_BUILD evidence only on Mac |
| DEVICE-912 | Xiaomi regression full 0.9.12 (capture, Sidebar, themes, icon, TTS) | DEVICE_TEST only with device logs |
| PLAY-PRIVACY | Public Privacy Policy HTTPS URL | Blocker for store |
| PLAY-LISTING | Store listing assets + short/full description EN (± VI) | See PLAY_STORE_READINESS |
| PLAY-SIGN | Play App Signing + AAB/release build | After APK_BUILD confidence |
| PLAY-DATA | Data safety + permissions justifications | Align with PRIVACY.md |

---

## Open — product (PO decision required before work)

| ID | Task | Notes |
|----|------|--------|
| R-BUBBLE-SIDEBAR | Research Bubble ↔ Sidebar gesture switch | **Not** approved for implementation |
| FEAT-TRANSLATE | Translate + Speak | Menu slot may exist; feature incomplete |
| FEAT-SUMMARIZE | Summarize + Speak | Same |
| FEAT-CLOUD-TTS | Cloud TTS production | Docs only in CLOUD_TTS_ARCHITECTURE |
| FEAT-BILLING | Google Play Billing | Plan UI + DEV entitlement only today |
| FEAT-OCR-SCREEN | OCR Screen Translate — Lens-style in-place overlay (Manh 2026-12-04) | Deferred, spec only — no implementation yet. Tap the OCR entry in the Smart Sidebar / bubble expand menu → menu hides → capture the current screen OURSELVES (MediaProjection or Accessibility `takeScreenshot()` API 30+; research 2026-12-01 proved NO official Intent/deep-link opens Google Lens in Translate mode) → OCR the visible text → translate → overlay the translated text IN PLACE, replacing the original text on screen at its own position, exactly like Google Lens screen translate (not a separate panel, not a list of translations). Target language = the app's translation target. Must handle: OCR bounding boxes → overlay positions, overlay window above other apps (same overlay permission as Lite), dismiss (X / Back restores the original screen), per-language text sizing. Architecture note in `docs/ARCHITECTURE.md` §19 + §33 (both ARCHITECTURE files). Xiaomi scroll model (09/12/2026, second-hand — APK NOT obtained): HyperOS 3 changelog says the Xiaomi Translate app translates "with continuous translation as you scroll"; the pre-HyperOS-3 overlay is a frozen one-shot and users complain about the missing scroll support (Xiaomi Community VN, 2026-05-18). Android notes for the live model (later, not v1): scroll detection via Accessibility `TYPE_VIEW_SCROLLED` events or re-screenshot + diff; re-translate loop with debounce (only when content changed); float panel with language/close controls while translating (Xiaomi shows floating controls; SeeLess already has the Smart Bubble / Lite overlay to build on). APK download attempts failed on all routes (APKPure/APKMirror Cloudflare, GetApps 404, otree.pro JS-gated) — teardown needs the file from Manh. Shared design home (do NOT duplicate): mac repo `TranManhTuanLabs/TransPeek`, `docs/RESEARCH/screenshot-capture/report.md` §7 (incl. §7.6 Xiaomi findings); this row holds only the Android-specific bits. Pro (Manh 09/12/2026): the live scroll re-translate model is a Pro feature on TransPeek (flag-gated in code, one-time purchase; frozen one-shot stays free) — SeeLess pricing TBD. |
| FEAT-CIRCLE-SEARCH | Circle to Search — select region → image search (Manh 2026-12-09) | Planned, spec only — no implementation yet. Android: NO way to trigger Lens / Circle to Search itself (CtS is a Pixel/Samsung system feature, no public API; Lens Translate has no Intent — proven 2026-12-01) — self-build: SeeLess captures the selected region itself (same capture as FEAT-OCR-SCREEN) → sends the image to Lens via ACTION_SEND (Lens accepts shared images, documented since Lens 1.1; verify the exact intent filter at implementation) with fallback Lens web upload in Custom Tab. That is Lens search mode, not Translate mode. PC: deferred, discuss later — drag a square like OCR capture (not a circle) → open a new tab in the default browser. Shared home: mac repo docs/RESEARCH/screenshot-capture/report.md §7.7. |
| FEAT-T2S-READ-FROM-WORD | Read from selected word to end of page — T2S pattern (Manh 2026-12-09) | Planned, awaiting Manh's re-test of the T2S app for a clearer spec of exactly what to build. T2S does it inside its own embedded WebView + JS bridge (labels the DOM, sends the selected text to native TTS); SeeLess can only do the in-app version — start reading from the selected word to the end of the text in the Full/Lite panels. Full inventory: `docs/RESEARCH/T2S_FEATURE_INVENTORY.md` (75 features). |
| PLAN-T2S-PORT-LIST | Manh re-tests the T2S app, then specifies which features to port | Waiting on Manh. After re-testing the T2S app he will say more clearly which features from the 75-feature inventory (`docs/RESEARCH/T2S_FEATURE_INVENTORY.md`) SeeLess should build, and in what order. |

---

## Explicitly closed / do not reopen

- Guaranteed background clipboard interception / clipboard daemon / polling  
- Accessibility-as-clipboard-reader for AutoSpeak  
- History / Saved Text library as core product  
- Cosmetic UI redesign loops (post-0.9.12 freeze)  
- Treating Sandbox as Android build server (PREBUILD = ENV_UNAVAILABLE is acceptable)

---

## Agent rule

Only one implementation agent at a time. Pick **one** Open row, implement or document, checkpoint, then stop for Human review when scope is release-sensitive.
