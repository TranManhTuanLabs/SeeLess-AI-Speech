# CLOUD_TTS_ARCHITECTURE.md

**Status:** Future design only — **no production implementation** in current tree.  
**Related:** `ARCHITECTURE.md`, Online voices UI placeholder in Settings (API key storage only).

## Goal

Optional cloud voices for users who provide their own API key, without breaking Free/local TTS.

## Target flow

```
User
  ↓
Voice / Settings (Cloud voice enable + API key)
  ↓
Cloud Voice Provider (e.g. Google Cloud TTS)
  ↓
API Key Manager (secure storage)
  ↓
Cloud TTS Request (network)
  ↓
Audio Response
  ↓
PlaybackController (same session ownership as local TTS)
  ↓
on failure / offline → Android system TTS fallback
```

## Principles

1. **Local TTS remains default** and the only path for Free plan core reading.
2. Cloud is **opt-in**; never required for clipboard → speak.
3. **Same PlaybackController boundary** — cloud is another `SpeechProvider`, not a parallel player.
4. **Fallback** to on-device Android TTS on network/API/quota failure.
5. **Privacy:** user must understand text may leave the device when cloud is enabled.

## Supported providers (future)

| Provider | Priority | Notes |
|----------|----------|--------|
| Google Cloud Text-to-Speech | First candidate | Matches Settings “Google Cloud TTS API key” UI placeholder |
| Others (ElevenLabs, etc.) | Later | Provider boundary: SeeLess selects engine; does not own full voice catalog UX |

## API key strategy

- **Near-term:** app-private storage (prefs already hold a placeholder key) → migrate to **EncryptedSharedPreferences** or Keystore-backed storage before any production cloud enablement.
- **Never** log full API keys.
- **Validation flow (future):** lightweight authenticated test request → success/fail UI; do not claim “Test API key” as live network until implemented.
- **User consent:** explicit toggle + short disclosure before first cloud speak.

## Failure & cost

- Network / 4xx / 5xx / quota → automatic **local TTS fallback** when possible; surface status message.
- Cost / quota: user-owned key; SeeLess does not bill cloud usage; document “your Google Cloud billing applies”.

## Non-goals (current phases)

- No Play Billing unlock for cloud.
- No shipping embedded third-party SDK that phones home without consent.
- No changing Capture / ActiveText / Smart Bubble architecture for cloud.

## Implementation gate

Only after:

1. This doc reviewed  
2. Privacy Policy updated for cloud  
3. Encrypted key storage  
4. `SpeechProvider` implementation + tests + offline fallback proven  

Until then: Settings Online voices remains **UI preparation only**.
