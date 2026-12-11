# Troubleshooting — SeeLess AI Speech (Android)

Lessons from hard bugs only, so the next AI does not repeat the same
investigation. This is not a bug log: a routine bug fixed in one try
gets a commit message and one `CHANGELOG.md` line, nothing here.
Raw test feedback and crash logs are never recorded in docs.

Add an entry only when a bug resisted 2–3 fix attempts, or the root
cause was non-obvious platform behaviour. Keep each entry short:
symptom, root cause, fix, evidence, ruled out. Newest first.

## Entry format

```
## YYYY-MM-DD — Short symptom title

- **Symptom:** what was observed.
- **Root cause:** what actually caused it, with evidence.
- **Fix:** what resolved it (commit / PR if known).
- **Ruled out:** hypotheses already disproven, so they are not retried.
```

## 2026-12-03 — Lite panel covers the Google Translate popup

- **Symptom:** tapping Translate in Lite opened Google Translate
  underneath the Lite panel; the popup was not visible or usable.
- **Root cause:** the Lite panel is a `TYPE_APPLICATION_OVERLAY`
  window, which always sits above normal app windows, while the
  Translate popup is a dialog-themed normal Activity. It can never
  float above the panel. Android also gives no reliable signal for
  when the user closes the popup.
- **Fix:** Translate hides the Lite panel (pause only); the panel
  returns by itself after 6 s at the same word, still paused, or on
  a bubble tap. The 6 s is a heuristic for a quick lookup, not a
  guarantee: stay in Translate longer and the panel returns over the
  open popup, and translating a second word then sends new text to a
  popup still holding the old word — close Translate before picking
  the next word. Evidence: live test on Build #123;
  `FEATURES/FAST_READ.md` §2.
- **Ruled out:** leaving the panel visible (tried 2026-12-03,
  reverted); detecting popup close with a trampoline activity
  (fragile across Android versions and OEMs).

## 2026-12-03 — System selection menu never appears in Lite

- **Symptom:** long-press selection in the Lite overlay showed no
  system floating menu, and no way to add a Translate action.
- **Root cause:** two platform facts, traced in real code and
  AOSP/Compose source 2026-12-02: the overlay window has no
  `DecorView`, so `ViewRootImpl.startActionModeForChild()` always
  returns null; Compose's `AndroidTextToolbar.showMenu` only wires
  Copy/Paste/Cut/Select All and never receives the selected text.
- **Fix:** the app draws its own menu via a custom `TextToolbar`
  (`ReaderTextToolbar` + `ReaderSelectionMenuHost`): Translate, Copy,
  Select All, ⋮ for Share + Search the web. Detail:
  `FEATURES/FAST_READ.md` §2.
- **Ruled out:** waiting for the system menu in an overlay window;
  extending Compose's default toolbar with a Translate action.

## 2026-12-01 — Word-sync highlight depends on the TTS engine firing onRangeStart

- **Symptom:** word highlight follows the voice on some engines and
  only advances phrase by phrase on others.
- **Root cause:** `TextToSpeech.onRangeStart` is engine-dependent;
  not every engine or OEM build fires it. Assuming it always fires
  leaves the pointer stuck or drifting.
- **Fix:** `WordPlayer` uses range starts when the engine fires them
  and phrase advance otherwise, with `TokenIndexMap` mapping char
  offsets back to word indices; callbacks are fenced by utteranceId
  so stale events are dropped. Per-engine device checks (Google TTS
  vs others) are still owed after CI green. Detail:
  `FEATURES/FAST_READ.md` §3 and §6.
- **Ruled out:** timer-only fallback advancing a whole line — that
  skipped whole sentences in Basic when a phrase failed; a failed
  phrase is now retried once, then the player steps exactly one
  phrase.

## 2026-12-01 — Lite overlay silent while words advanced on the timer

- **Symptom:** Lite opened and the words advanced, but no voice.
- **Root cause:** the Lite overlay held the startup speech provider
  instance, whose resolver is empty; the working provider is only
  resolved lazily at speak time.
- **Fix:** Lite resolves the speech provider lazily at speak time
  (supplier, not the startup instance). Detail:
  `FEATURES/FAST_READ.md` §2.
- **Ruled out:** speaker toggle state — the words advancing proved
  the timer driver ran; only the speech path was empty.

## Links

- [Decisions](DECISIONS.md)
- [Architecture](ARCHITECTURE.md)
- [Fast Read feature doc](FEATURES/FAST_READ.md)
- [Structure map](STRUCTURE_MAP.md)
