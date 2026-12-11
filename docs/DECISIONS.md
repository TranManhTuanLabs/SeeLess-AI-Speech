# Decisions — SeeLess AI Speech (Android)

Every locked decision, with the reason. New decisions append here;
nothing is removed, only superseded (note the date). Detail lives in
the linked doc — this file records *what* was decided and *why*, so a
settled question is not re-litigated. Architecture as it currently
stands: `ARCHITECTURE.md`. Hard-bug lessons: `TROUBLESHOOTING.md`.
The `ADR/` folder is a signpost only, not a parallel record
(see `ADR/README.md`).

## Direction

- **Speech layer for Android, not another TTS app:** clipboard-first /
  focused capture, Smart Bubble, provider-first TTS. The app should
  feel like a system capability: see text, copy, tap the bubble,
  speech starts, bubble edge-docks, the user continues what they were
  doing. Source: `../AI_CONTEXT.md` (Identity, Vision).
- **Smart Bubble is core product interaction, not decoration.**
  Primary bubble tap = Capture+Speak, **never** Pause/Resume.
  Presentation states (`Hidden` / `EdgeIdle` / `Active` / `Expanded`)
  are separate from playback states; invariant: Playing or Paused →
  presentation Active (Docked). Source: `../AI_CONTEXT.md`
  (Canonical Architecture Summary).
- **ActiveText, not History:** captured text lives only for the
  current session so contextual actions can use it. No History, Saved
  Text, or Text Library as core product — explicitly closed, do not
  reopen. Source: `../AI_CONTEXT.md` §5, `TASK_QUEUE.md`.
- **AutoSpeak is best-effort only.** No guaranteed background
  clipboard interception, no polling daemon, no
  Accessibility-as-clipboard-reader — explicitly closed. Android does
  not reliably expose other apps' clipboard changes, and chasing it
  with OEM hacks costs more than it returns. Source:
  `../AI_CONTEXT.md` §4, `TASK_QUEUE.md`.

## Stack

- **Native Android, Kotlin, Gradle multi-module** (`:app`, `:core`,
  `:capture`, `:overlay`, `:playback`, `:providers-api`,
  `:providers-android`, `:providers-local`, `:providers-cloud`,
  `:reader`, `:ai`). Package `com.seeless.ai.speech`. Module map:
  `STRUCTURE_MAP.md`.
- **Provider-first speech:** playback talks to a `SpeechProvider`
  abstraction, never directly to one engine, so Android system TTS,
  local, and cloud engines sit behind one boundary with discovery and
  ranking. Source: `../AI_CONTEXT.md`, `ADR/README.md` (DOC-023).
- **AI and Speech are separate:** the `:ai` module is optional and not
  required for speech; text actions must not become a dependency of
  the speak path. Source: `ADR/README.md` (DOC-023),
  `STRUCTURE_MAP.md`.
- **PlaybackController owns playback states.** Other components do
  not invent parallel playback state. The reader is the one documented
  exception for pause (below). Source: `../AI_CONTEXT.md`
  (Documentation ownership), `CONTRACTS/PLAYBACK_CONTROLLER.md`.

## Features

- **Fast Read: one shared mode setting** (`speak` / `fast_read`,
  Manh 2026-12-01). The Smart Bubble expand-menu row is a shortcut
  into the same Settings value — change it in either place, both
  remember. Tap in Fast Read mode reads at once; the Read tab's
  "Open Lite overlay" still opens paused. Detail:
  `FEATURES/FAST_READ.md` §2.
- **Lite panel:** centred floating panel, not full-screen, topbar +
  bottom bar controls, X top-right stops and exits, drag only by the
  topbar so dragging never fights reading gestures. Finished reading
  → congratulations + confetti in the panel ~3 s, then Lite auto-hides
  and the Smart Bubble stays. Detail: `FEATURES/FAST_READ.md` §2.
- **Reading gestures are core, shared by Lite and Full:** tap selects
  (line or word by style), pinch and continuous vertical swipe change
  font size on one scaling path, horizontal drag scrubs with the
  finger and resumes only if it was playing. One shared settings
  store, so both surfaces always agree. Detail:
  `FEATURES/FAST_READ.md` §2, `FEATURES/READER_SPEC.md` §6.
- **Four reading styles: Focus 1 / Focus 2 / Basic 1 / Basic 2**
  (round #4, 2026-12-02). The display label is **Focus**; "RSVP" stays
  the engine name in code and docs. Default Focus 2. Focus 1 paused
  keeps the playing layout with around-text shown fully; Focus 2
  paused shows full content with word tap; Basic 1 tap selects a
  line; Basic 2 tap selects a word. Around-text is a toggle, sized as
  a % of the focus size ("Context size", default 40%), default on.
  Detail: `FEATURES/FAST_READ.md` §2.
- **Dictionary links on selection** (Manh 2026-12-03): a row of
  dictionary links appears when text is selected, in Full and Lite,
  lookup word = the selected word. Opening method is a persisted
  Settings chooser (Custom Tab / WebView); the shipped first commit
  opens a Chrome Custom Tab with browser fallback, WebView follows as
  a separate commit. Detail: `FEATURES/FAST_READ.md` §2.
- **The app draws its own selection menu** (round #6, 2026-12-03):
  the system floating menu never appears in the Lite overlay (no
  `DecorView`) and Compose's toolbar cannot add Translate, so a
  custom `TextToolbar` draws Translate / Copy / Select All / ⋮.
  Detail: `FEATURES/FAST_READ.md` §2, `TROUBLESHOOTING.md`.
- **Celebration confetti is hand-drawn Canvas, no Lottie**
  (2026-12-03): Lottie was confirmed as a CI lifecycle trigger
  (Builds #83/#84/#93) and removed with its asset. Detail:
  `FEATURES/FAST_READ.md` §2.

## Architecture

- **Capture is source-agnostic:** clipboard is one capture source
  (the primary daily path), alongside focused Activity, Share,
  ProcessText, and manual capture, all feeding ActiveText. Focused
  `ClipboardCaptureActivity` is the reliable read path. Source:
  `../AI_CONTEXT.md` §4, `FEATURES/TEXT_CAPTURE.md`.
- **One shared `WordPlayer`, two drivers:** one word pointer driven
  by a WPM timer (visual/silent) or by speech (phrase-by-phrase via
  `SpeechProvider`, word sync from `TextToSpeech.onRangeStart` when
  the engine fires it, phrase advance otherwise). Pause keeps the
  pointer; resume re-speaks the current phrase. The `:reader` module
  is pure logic with no Android UI, so Lite and Full share one
  engine. Detail: `FEATURES/FAST_READ.md` §3.
- **One voice at a time, both ways:** Speak starting pauses the
  reader; reader playing plus a listen action pauses the reader
  where it stopped. Reader pause bypasses `PlaybackController`
  (whose pause is stop + replay-from-start) and only notifies it for
  the one-voice rule. Detail: `FEATURES/FAST_READ.md` §3 and §6.
- **Smart Sidebar auto-tuck, not auto-hide** (Manh 2026-12-01): 3 s
  after the last touch the sidebar tucks to a half-peek at the edge,
  still visible and tappable. The old 8-minute auto-hide
  (`IdleReadyTimeout`) is deleted, not disabled, and must not be
  re-enabled. Detail: `FEATURES/FAST_READ.md` §2 and §5.

## Documentation

- **Doc roles, no dumping grounds (Manh, 2026-12-12):** this file
  records locked decisions and reasons, separate from
  `ARCHITECTURE.md`, which describes the system as it currently
  stands. `CHANGELOG.md` records only what changed, 1–2 lines per
  entry. `TASK_QUEUE.md` holds only open, waiting, and deferred work.
  Raw test feedback and crash logs are not recorded in docs; only the
  lesson from a hard bug goes to `TROUBLESHOOTING.md`.
- **One `DECISIONS.md`, no parallel ADR record (Manh, 2026-12-12):**
  all three TransPeek-family repos record decisions in one
  `DECISIONS.md`. `docs/ADR/` is kept as a signpost and reference for
  big-project ADR practice. Switch to per-file ADR only if many
  people review decisions, this file grows too long to search, or an
  architecture decision is disputed and needs its own record; then
  split the large entries into numbered ADRs and this file becomes
  the index. See `ADR/README.md`.

## Links

- [Architecture](ARCHITECTURE.md)
- [AI context](../AI_CONTEXT.md)
- [Troubleshooting](TROUBLESHOOTING.md)
- [ADR signpost](ADR/README.md)
- [Structure map](STRUCTURE_MAP.md)
- [Fast Read feature doc](FEATURES/FAST_READ.md)
- [Task queue](TASK_QUEUE.md)
