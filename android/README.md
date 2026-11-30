# SeeLess AI Speech — Android

Package: `com.seeless.ai.speech`  
Version baseline: `0.1.0-web.001`

## Modules (ARCHITECTURE.md)

| Module | Role |
|--------|------|
| `:app` | UI shell, navigation, composition |
| `:core` | Domain models (ActiveText, session state) |
| `:common` | Shared utilities only |
| `:capture` | Text capture (clipboard-first) |
| `:overlay` | Smart Bubble UI |
| `:playback` | PlaybackController |
| `:providers-api` | SpeechProvider contract |
| `:providers-android` | Android TTS implementation |
| `:providers-local` | Future offline providers |
| `:providers-cloud` | Future cloud providers |
| `:ai` | Optional text intelligence (not MVP) |

## Open in Android Studio

1. Open the `android/` directory as the project root.
2. Sync Gradle (requires Android SDK).
3. Run `:app` on device/emulator.

## Implementation order

See `docs/CHANGELOG.md` and `docs/TASK_QUEUE.md`.

Do **not** implement Smart Bubble before speech core (ActiveText → SpeechProvider → PlaybackController) works.
