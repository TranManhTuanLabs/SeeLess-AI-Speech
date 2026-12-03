# Git, CI Test & Build Workflow Setup (SeeLess AI Speech)

**Repo:** `TranManhTuanLabs/SeeLess-AI-Speech` (public, branch `main`)
**Baseline:** `0.9.12-FreePlan-Stable-Release-OK` · versionCode `40`
**Updated:** 2026-12-04 (branch builds publish their own pre-release `v<version>-<run>-branch`; workflow-only changes no longer trigger CI; see §2 and §6)

This doc is the setup + intervention log for Git + CI + build, in the same
role as the `GIT-CI-BUILD-SETUP.md` in the TransPeek (mac) repo. The working
rules below are Manh's standing rules from TransPeek, adapted to Android.
Project operating rules live in `AGENTS.md`; product state in
`docs/PROJECT_STATE.md`; gates in `BUILD_STATUS.md`.

> **Note on the name (Manh, 2026-12-02):** `GIT-CI-BUILD-SETUP.md` is the optimal name — every word earns its place: **GIT** — git setup, branches, push; **CI** — workflows and runner; **BUILD** — build pipeline, artifact, pre-release; **SETUP** — setup + intervention log. The title already says "Git, CI Test & Build Workflow Setup": the test step lives inside the build workflow, so "BUILD" here means the whole build pipeline, not just compiling.

---

## 1. Local build (Mac — the current way, no CI needed)

Manh's Mac already has Android command line tools and builds a debug APK
without GitHub CI. That stays the primary way to build for live testing.

```bash
cd android
./gradlew :app:assembleDebug
# APK: android/app/build/outputs/apk/debug/app-debug.apk
```

Full requirements: `BUILD.md` / `BUILD_FROM_ZERO.md` (JDK 17, SDK 35,
Gradle wrapper 8.9 — always `./gradlew`, never a global Gradle install).
`android/local.properties` (SDK path) is per-machine and never committed.

## 2. Workflows (`.github/workflows/`)

| Workflow | File | Trigger | What it does |
|----------|------|---------|--------------|
| Build | `build.yml` | Push to `main` + `feature/**` / PR to `main`, manual | Build first (`./gradlew :app:assembleDebug`), then unit tests (`./gradlew testDebugUnitTest`, JUnit4 in `core`, `capture`, `overlay`, `playback`, `providers-api`, `providers-android`, `reader`); uploads artifact `SeeLess-Android-<run number>` on `main`, `SeeLess-Android-<run number>-branch` on feature branches (30 days) — only when build AND tests are green, so a red test never ships an APK. The APK inside the artifact is renamed to `SeeLess-AI-Speech-<version>-<run>.apk` (Rename APK step; version from `appVersionName`, falling back to `versionName`, fails loudly if neither parses). On `main` pushes it also publishes a public pre-release `v<version>-<Build run>` (the preview number IS the Build run number); older previews are deleted, `-saved` tags are kept. Feature-branch pushes publish their own pre-release too, `v<version>-<Build run>-branch` (the tag carries no branch name — Manh 2026-12-04: "-branch is enough"), so the APK is on the Releases page without digging into the Actions run; a later build deletes only older previews of THAT branch (filtered by the branch each release targets — `target_commitish`), never main's, never another branch's, never `-saved` |
| Release | `release.yml` | Manual dispatch only | Builds release AAB + APK, creates a **draft** GitHub release |

Runner for both: `ubuntu-latest`, JDK 17 (Temurin), Android SDK 35 +
build-tools 35.0.0, Gradle 8.10.2 via wrapper.

**Docs-only and workflow-only changes do not trigger CI** — all workflows use `paths-ignore`
for `docs/**`, `**/*.md`, `marketing/**`, `.github/workflows/**` (the workflow entry added 2026-12-04, Manh: editing a workflow must not burn a CI run; Mac already had it).

**Every code push builds the app artifact — but only when the build AND the unit tests are green.** There is no opt-in flag for building; the Build workflow runs on each push to `main` and `feature/**` branches so Manh can always download the newest debug APK from the Actions run (branch builds carry a `-branch` artifact suffix). A red test stops the job before the artifact upload, so no APK ships from a red run.

**Release is dispatch-only, never by pushing a tag.** `release.yml` takes a
`version_name` input (e.g. `0.9.13`). `gh release create` fails if the tag
already exists, so a version can never be silently overwritten.

**Signing is not set up yet.** There is no keystore and no Play Developer
account (see `docs/TASK_QUEUE.md` PLAY-SIGN). Until then `release.yml`
uploads **unsigned** artifacts to a **draft** pre-release labelled
"internal testing only, NOT for the Play Store". When a keystore exists, set
these repository secrets and the same workflow signs both artifacts:
`ANDROID_KEYSTORE_BASE64`, `ANDROID_KEYSTORE_PASSWORD`,
`ANDROID_KEY_ALIAS`, `ANDROID_KEY_PASSWORD`.

Version single source of truth: `android/app/build.gradle.kts`
(`versionCode` / `versionName`). Do not hard-code the version anywhere else.

## 3. Working rules (Manh's standing rules, from TransPeek)

- **Short work, do it at once.** Long, unclear or multi-part work: present
  the frame first for approval, then summarise what landed.
- **Batch small fixes:** group 3–4–5 small fixes into 1 commit + 1 CI run +
  1 test round. Never push one fix per commit. Exception: risky work where
  a later step depends on an earlier one — split it into small steps, one
  commit per step, so a red CI points at the exact step and a revert keeps
  the good part.
- **Branches:** small fixes go straight to `main`. Larger feature work goes
  on a feature branch; merge by PR only after CI is green on the branch and
  Manh has live-tested the branch build. Before merging, sync `main` INTO
  the branch first (merge main → branch), resolve conflicts ON the branch,
  get CI green on the branch again, THEN merge via PR — never merge a stale
  branch straight into main. A branch is deleted only when its work is
  fully done and nothing more will be developed on it — until then, merge
  to main in rounds as it improves and keep the branch. Main stays green.
- **Sync before pushing:** local must be synced to the newest `main` before
  pushing; re-apply the latest edits on top. Never push from stale code.
- **After every push, monitor the newest CI run to its conclusion**, then
  report green (with the artifact download link) or genuinely red (workflow
  + run number + failing step). A run cancelled by a newer push
  (concurrency cancel) is normal — do not report it.
- **CI logs via the API are blocked (403).** Check run status via the API
  (allowed, poll sparsely, 5–10 min apart while a run is running, then stop);
  read logs directly in the browser.
- **Code comments:** every code block carries a short comment stating its
  purpose (what the block is for), not a long explanation. One or two lines.
- **Verify names in the official reference first.** API / enum / syntax
  names come from the official docs (Android Developers, Kotlin), never from
  memory or a third-party page. Read the project's real source before
  choosing an implementation. Native first: use the platform control when it
  is good enough; only build custom when native does not cover it, and say so
  first.
- **Never invent a PASS.** `SOURCE` / `PREBUILD` / `APK_BUILD` /
  `DEVICE_TEST` are separate gates (`BUILD_STATUS.md`). Only terminal
  `BUILD SUCCESSFUL` counts as `APK_BUILD` PASS; only real-device evidence
  counts as `DEVICE_TEST` PASS.
- **One implementation agent at a time** (`AGENTS.md` §3). Repo state is
  permanent, chat is temporary — decisions and results go into docs + Git.

## 4. GitHub access limits for this repo

- **Default GitHub web rule:** pretend Muse is NOT logged in to GitHub in
  the browser. When stuck, Manh does the GitHub step manually. Only use the
  browser GitHub session when Manh explicitly grants it for a repo.
- The browser-login grant Manh gave for TransPeek (mac + Windows) and
  SeekZip was **extended to SeeLess on 2026-12-01**, same scope (push
  commits, edit files including workflows, read CI logs without asking each
  time), until **~2026-12-06**. After that it reverts to the default rule
  above and must be re-granted. It does not cover any other repo.
- **The GitHub connector cannot create or edit workflow files (403,
  Workflows permission missing).** Workflow files must reach the repo from
  Manh's Mac (push) or via the browser when granted — never via the
  connector. Other files can go via the connector snapshot push.
- Single-file writes ask for fresh approval each time; an approval card
  expires 30 minutes after it is requested.

## 5. First push (repo was empty)

The repo had 0 commits when the workflows were drafted. The first push is
the full source baseline (ZIP
`SeeLess-AI-Speech-0.9.12-FreePlan-Stable-Release-OK-Agent-Handoff-Full-Source.zip`
from Drive, 2026-12-01) + `.github/workflows/` + this doc + root
`.gitignore`. Before pushing, verify: no secrets / keystore /
`local.properties` / `google-services.json` in the tree (checked 2026-12-01:
none), and `android/.gradle/` + `android/.kotlin/` + `**/build/` are ignored.

## 6. Intervention log

| Date | Run / change | What happened | Fix / outcome |
|------|--------------|---------------|---------------|
| 2026-12-01 | — | Source ZIP downloaded from Drive, extracted locally; repo confirmed empty (409). Workflows + this doc drafted locally, not yet pushed. | Awaiting Manh's decision to push (see TASK_QUEUE `CI-WORKFLOWS`). |
| 2026-12-01 | Push #1 | Manh said "push now" + granted browser GitHub for SeeLess until ~06/12 (same scope as TransPeek/SeekZip). Snapshot push #1: UTF-8 text files except `.github/workflows/` and binaries (connector cannot push either). Binaries (19 files) + 3 workflows go via browser next. | — |
| 2026-12-01 | Push #1 (cont.) | Connector snapshot commit `69daaa98` (186 text files); browser pushed 19 binaries in 8 commits + 3 workflows in commit `8c7fa89`. Repo: 11 commits on main. | Source + workflows live. |
| 2026-12-01 | Tests #1 / Build #1 — RED | Both failed in "Set up Android SDK": setup-android defaults to `packages: tools platform-tools`, Google removed the obsolete `tools` package (sdkmanager exit 1). | Fix: `packages: ''` in all 3 workflows; existing sdkmanager step installs `platforms;android-35`, `build-tools;35.0.0`, `platform-tools`. Commit `02854b5` via browser. |
| 2026-12-01 | Tests #2 / Build #2 — RED | Both failed with `./gradlew: Permission denied` (exit 126). `gradlew` lost its executable bit when the Drive ZIP was unpacked + pushed (neither preserves file modes); local copy confirmed `-rw-r--r--`. | Fix: `chmod +x gradlew` step before the first gradlew command in all 3 workflows. Commit `f69f633` via browser. |
| 2026-12-01 | Tests #3 — RED / Build #3 — GREEN | Build #3 green (4m 04s), artifact `SeeLess-Android-3` (15.5 MB). Tests #3 failed at compile, before any test ran: `TextNormalizerTest.kt` has literal newlines inside `"..."` string literals (invalid Kotlin). Bug was already in the source ZIP; Manh's local debug builds never compile unit tests, so it never showed. | Fix: rewrite the two strings with `\n` escapes, use the existing `input` variable. Commit `3dd2969` via connector. |
| 2026-12-01 | Tests #4 — RED / Build #4 — GREEN | Build #4 green, artifact `SeeLess-Android-4` (15.5 MB). Tests #4: 16 ran, 1 failed — `IdleReadyTimeoutTest.timer_runs_only_in_idle_ready_window` (AssertionError at line 11). Cause: test asserts the timer runs, but `IdleReadyTimeoutPolicy.ENABLED = false` (M1 lock: Bubble is the primary entry, auto-hide would remove it), so `shouldRunTimer()` always returns false. | Manh chose: fix the test to follow the M1 lock (do NOT re-enable the 8-minute rule). Test renamed `timer_disabled_while_m1_lock_off` + asserts `ENABLED` false. Commit `cad4df6` via connector. |
| 2026-12-01 | Tests #5 — RED / Build #5 — GREEN | Build #5 green, artifact `SeeLess-Android-5` (15.5 MB). Tests #5: 8 ran, 1 failed — `DefaultPlaybackControllerTest.play_success_reachesCompleted_whenProviderAutoCompletes` (AssertionError). Cause: `PlaybackController.onDone()` sets `Completed` then immediately `Idle`; the test expects `Completed` when `play()` returns. State machine doc draws `Completed` as terminal (no arrow back to Idle). IdleReadyTimeout test from #4 passed. | Manh chose fix A. Commit `89d1297` via connector (drop the immediate `Idle` transition in `onDone()`; tracker arming via `shouldRunTimer` keeps `Completed` in the Idle/Ready window). Tests #6 + Build #6 green (see next row). |
| 2026-12-01 | Tests #6 — GREEN / Build #6 — GREEN | Fix A confirmed: the failing `DefaultPlaybackControllerTest` passes. Build #6 green, artifact `SeeLess-Android-6` (15.5 MB). Main green. | — |
| 2026-12-01 | Tests #7 / Build #7 — (this commit) | Manh decided: remove the `IdleReadyTimeout` auto-hide timer entirely (fights app behavior, user loses the interaction button) + fix drag-release not tucking to the edge. See `docs/CHANGELOG.md` 2026-12-01. | Removed `IdleReadyTimeoutPolicy` + `IdleReadyTimeoutTracker` + wiring + test; drag-release now uses `halfRetract = (lastState == EdgeIdle)`; docs updated in the same round. |
| 2026-12-02 | Merge Tests into Build | Manh chose: merge Tests + Build into one workflow (build first, APK only when green) — one run number per commit, like Mac/Win. | `build.yml` gains the test step after `assembleDebug` (+ test-reports upload on failure); `test.yml` deleted; this doc + `AGENTS.md` §23 updated in the same round. |
| 2026-12-03 | Tests #83 / Build #84 — RED (round #6, branch `feature/lite-overlay-improvements`) | Both failed at `:app:checkDebugAarMetadata`: Gradle could not find `lifecycle-viewmodel-2.8.7.aar` for `androidx.lifecycle:lifecycle-viewmodel-android:2.8.7` (sought at `.../lifecycle-viewmodel-android/2.8.7/lifecycle-viewmodel-2.8.7.aar`, HTTP 404). NOT code, NOT cache: the repo has 0 Actions caches (verified on the Caches page); the file under its correct name `lifecycle-viewmodel-android-2.8.7.aar` EXISTS (HTTP 200) and Google's own `.module` metadata points to it; the file Gradle wants exists only under the OLD module path `lifecycle-viewmodel/2.8.7/`. Working hypothesis (unproven): Google renamed the artifact to `-android` in Lifecycle 2.8.x and the names do not line up — the old-name module (`lifecycle-viewmodel`, still pulled in by `lifecycle-viewmodel-compose:2.8.7`) and the new `-android` module disagree on the file name. | Re-runs (attempt 2, attempt 3 after confirming 0 caches) did not fix it on their own; attempt 3 triggered 01:56, check ~02:12. A/B test (lottie-compose removed, `1b8d9e4`): Build #89 — 0 lifecycle lines in the log, dependency resolution passed (238 tasks), failed only at `:app:compileDebugKotlin` — `ReaderSelectionMenu.kt:216 Unresolved reference 'positionInRoot'` (pre-existing round #6 menu code, `d787a97`; masked before because resolution failed first). Root cause: `positionInRoot()` is a top-level extension in Compose 1.7.5 (`LayoutCoordinates.kt:195`, `= localToRoot(Offset.Zero)`) and the file never imported it. Fix `55d8b75`: `it.localToRoot(Offset.Zero)` (verified against the real 1.7.5 sources jar). Build #90: build step SUCCESS (compile + resolution pass), `Run unit tests` FAILED — exact failing test unknown from the API (logs 403, test-reports artifact needs auth). Lottie NOT restored; A/B verdict on lifecycle still open (2 clean resolutions without lottie vs 3 failures with it). Corrections: the 2.9.x bump suggestion above was ruled out (viewmodel-compose 2.9.4 still depends on the old names); the substitution fix was already in the code since 01/12. Lesson: when Gradle reports a missing AndroidX AAR, curl the file under BOTH the old and the `-android` names before blaming code or cache — and check the repo's Caches page before assuming cache poisoning. |
| 2026-12-03 | Build #90 — RED (round #6, branch `feature/lite-overlay-improvements`) | Build step SUCCESS (compile + dependency resolution pass); `Run unit tests` FAILED — 54 ran, 3 failed, all in `:reader`: (1) `ReaderCelebrationTest.elapsedNaturalText_minutes` — expected "1 minute, 30 seconds", got "1 minutes, 30 seconds"; (2) `ReaderViewModelTest.setContextSizeRatio...` — settings 0.60 but uiState 0.40; (3) `...elapsed seconds freeze...` — isFinished never true. | (1) Real code bug: the formatter only singularized minutes when seconds==0; fixed, and `completionText` now delegates to it (same fix, one source of truth). (2)+(3) The test setup was genuinely wrong, not production code: the ViewModel runs on `backgroundScope`, and `advanceUntilIdle()` deliberately skips background-scope tasks (coroutines-test 1.9.0 `TestCoroutineScheduler.advanceUntilIdle` stops when no FOREGROUND events remain) — the combine+stateIn sharing coroutine never ran, so uiState stayed at its initial value AND the ticker never ticked. Proven with a standalone repro of the same wiring (backgroundScope+advanceUntilIdle stays 0.40/false; +runCurrent or scope=this goes 0.60/true) and the 1.9.0 source; player/ticker/finish wiring proven fine by `WordPlayerTest`. Fix (test-only, expectations unchanged): `runCurrent()` for immediate propagation, `advanceTimeBy(10_000)` to also move the ticker's virtual clock. Passing the test scope itself was tried in the repro and rejected (values propagate but runTest teardown hangs on the never-ending sharing coroutine). Verified locally with a kotlinc harness (same Kotlin 2.0.21 + coroutines 1.9.0): 54/54 pass. Lottie still NOT restored (A/B open); awaiting CI. |
| 2026-12-03 | Build #93 — RED (clean re-test with lottie restored, branch `feature/lite-overlay-improvements`, commit `0b386bd`) | Lottie restored exactly: both files byte-identical to pre-A/B code (diff vs `a073fab^` empty); `implementation(libs.lottie.compose)` + the `CelebrationAnimation` Lottie player back, `R.raw.confetti` intact. Build #93 (run `46968945168`, job `143777788112`): step "Build debug APK" FAILED (exit 1); "Run unit tests" skipped (build-first). Exact Gradle error NOT determinable from the API — check-run annotations only say "Process completed with exit code 1" (plus a Gradle cache-restore 400 warning and Node 20 / setup-java v4 deprecation warnings, none of which names the failing task). | A/B conclusion still open: if the log shows the `lifecycle-viewmodel-2.8.7.aar` error again, lottie is confirmed as the trigger; if it shows a compile/infra error, the trigger is elsewhere. Needs a browser log read of job `143777788112` before any verdict. Do NOT start the dependency-tree dump unasked. |
| 2026-12-03 | Build #93 verdict: LOTTIE CONFIRMED + dropped (round #6, branch `feature/lite-overlay-improvements`) | Browser log read of job `143777788112` (Build #93, commit `0b386bd`): the SAME error verbatim — `:app:checkDebugAarMetadata FAILED`, `Could not find lifecycle-viewmodel-2.8.7.aar (androidx.lifecycle:lifecycle-viewmodel-android:2.8.7)`, same Google Maven URL, no Kotlin compile error. Tally: 3 failures with lottie (#83/#84 attempts, #93), 2 clean resolutions without it (#89 dependency pass, #92 green), red again on exact restore. `lottie-compose` 6.7.1 is already the latest version (Maven Central, 2026-12-03) — no upgrade path. | Manh (04:10) chose: drop Lottie entirely, draw the celebration by hand with Canvas (same as Mac/Windows). The dependency-tree dump (Build #95, commit `0bbb5c9`, dump step in `build.yml`) was cancelled as moot and `build.yml` restored to the original (commit `1a1119d`). `CelebrationAnimation` is now a hand-drawn Canvas burst (gold stars ~15%, streamers ~18%, circles/rects, 3 s, gravity + fade); `lottie-compose` + `res/raw/confetti.json` removed, zero `lottie` references left in code/config. Lesson: a dependency whose POM shows no link to the failing artifact can still be the trigger — the A/B test (remove → green, restore exactly → same error) is the proof, not the POM. |
| 2026-12-03 | Build #100 — RED (round #6, branch `feature/lite-overlay-improvements`, commit `89b42e1`) | First red AFTER the Lottie drop: `:app:compileDebugKotlin FAILED` — `ReaderCelebrationUi.kt:38:20 Unresolved reference 'minOf'`. ZERO "lifecycle" lines in the log — the lifecycle error did NOT recur after Lottie was removed, so the "Lottie is the trigger" conclusion stands; this is a plain compile error in the new hand-drawn Canvas file. Root cause: the file imported `kotlin.math.minOf`, but `minOf` is NOT in `kotlin.math` (verified: `kotlin.math/min-of.html` is 404 on kotlinlang.org). | Fix: delete that one import line — `minOf` lives in `kotlin.comparisons`, which is a Kotlin default import, so `minOf(canvasSize.width, canvasSize.height)` (line 134, Float args) needs no import at all. Other `kotlin.math` imports (`PI`, `cos`, `sin`) are real and stay. Lesson: `minOf`/`maxOf` are `kotlin.comparisons`, not `kotlin.math` — check the package before importing a stdlib function from memory. |
| 2026-12-03 | Build #132 RED + Build #134 bad workflow (branch `feature/dictionary-custom-tab`) | #132: `:app:checkDebugAarMetadata` FAILED — `androidx.browser:browser:1.10.0` needs compileSdk 36 + AGP 8.9.1, app is on 35 / 8.7.2 (verified from the AAR metadata on Google Maven; 1.9.0 needs 36 too). Fix: pin browser to 1.8.0 (newest fitting SDK 35). Then the APK-rename upload (commit `71df0f2`) replaced the branch's MERGED workflow (168 lines, tests + pre-release) with a STALE local copy (83 lines, build-only) — 89 lines deleted, unit tests + pre-release steps gone from the branch. Cause: the local clone's `build.yml` was stale (workflows only ever change via browser, never via connector push, so the local copy never updates); Muse trusted the local file without fetching the remote one first. | Pin pushed as `0a0a748`; Build #133 GREEN. Workflow restored by uploading the merged workflow + Rename APK step (commit `52624cd`, verified byte-identical to the prepared file via API); the Rename APK step reads the version from `appVersionName` with a `versionName` fallback so it works on main too. Build #134 (from the bad upload) has no unit tests — do not test it; #135 is the real check. Lesson: BEFORE replacing a whole workflow file, ALWAYS fetch the remote file and diff it against the local copy — never trust the local copy. |
| 2026-12-04 | Branch pre-release in `build.yml` (Manh approved, same as Mac + Windows) | Only main published a pre-release, so a branch build had to be downloaded by hand from the Actions run page. Fix: new steps in `build.yml` (pushes to `feature/**` only, green build + tests only): tag `v<version>-<Build run>-branch`, `--target` the branch, re-run safe (upload `--clobber` if the tag exists). Cleanup keeps only the newest preview of the same branch (filtered by `target_commitish` — the tag carries no branch name). Main's behavior is untouched. Also `.github/workflows/**` added to `paths-ignore` (push + PR), so workflow-only edits start no run. | Build #151 attempt 1 failed on a Maven Central 429 at "Build debug APK" (infra, not code — the commit only changed the workflow); re-ran failed jobs, attempt 2 GREEN and published the first branch preview `v0.9.12-151-branch` (APK `SeeLess-AI-Speech-151-branch.apk`, 17,142,988 bytes). Verified via API: tag targets `feature/dictionary-custom-tab`. |
