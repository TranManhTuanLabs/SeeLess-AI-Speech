# GIT-CI-BUILD-SETUP.md — SeeLess AI Speech

**Repo:** `TranManhTuanLabs/SeeLess-AI-Speech` (public, branch `main`)
**Baseline:** `0.9.12-FreePlan-Stable-Release-OK` · versionCode `40`
**Updated:** 2026-12-01 (workflows drafted locally from the Drive source ZIP;
repo was still empty at that time — see §6)

This doc is the setup + intervention log for Git + CI + build, in the same
role as the `GIT-CI-BUILD-SETUP.md` in the TransPeek (mac) repo. The working
rules below are Manh's standing rules from TransPeek, adapted to Android.
Project operating rules live in `AGENTS.md`; product state in
`docs/PROJECT_STATE.md`; gates in `BUILD_STATUS.md`.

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
| Tests | `test.yml` | Push to `main` + `feature/**` / PR to `main` | `./gradlew testDebugUnitTest` (JUnit4 tests in `core`, `capture`, `overlay`, `playback`, `providers-api`, `providers-android`, `reader`) |
| Build | `build.yml` | Push to `main` + `feature/**` / PR to `main`, manual | `./gradlew :app:assembleDebug`, uploads artifact `SeeLess-Android-<run number>` on `main`, `SeeLess-Android-<run number>-branch` on feature branches (30 days) |
| Release | `release.yml` | Manual dispatch only | Builds release AAB + APK, creates a **draft** GitHub release |

Runner for all three: `ubuntu-latest`, JDK 17 (Temurin), Android SDK 35 +
build-tools 35.0.0, Gradle 8.9 via wrapper.

**Docs-only changes do not trigger CI** — all workflows use `paths-ignore`
for `docs/**`, `**/*.md`, `marketing/**`.

**Every code push builds the app artifact.** There is no opt-in flag for
building; the Build workflow runs on each push to `main` and `feature/**`
branches so Manh can always download the newest debug APK from the Actions
run (branch builds carry a `-branch` artifact suffix).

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
  Manh has live-tested the branch build. Delete merged branches promptly.
  Main stays green.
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
