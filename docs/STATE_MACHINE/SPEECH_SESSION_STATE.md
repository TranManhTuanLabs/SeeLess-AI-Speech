# STATE_MACHINE — Speech session (0.9.12)

**Owner:** `PlaybackController`  
**Enum:** `SpeechSessionState` in `:core`

---

## States

```text
Idle → Preparing → Playing ⇄ Paused → Completed
                      │           ↓
                      └──────→ Stopped / Error
```

| State | Meaning |
|-------|---------|
| Idle | No active session |
| Preparing | Starting provider |
| Playing | Audio out |
| Paused | Suspended |
| Completed | Natural end |
| Stopped | User/system stop |
| Error | Provider/session failure |

`isActivePlayback()` = Preparing ∨ Playing ∨ Paused.

---

## Commands (actual)

- Play / speak ActiveText (chunked in provider)
- Pause / Resume
- Stop
- Replay = new play of current ActiveText from start

**Seek:** NOT IMPLEMENTED — do not document as available.

---

## Independence

Bubble Hidden ≠ session Stopped. MediaSession / FGS may continue while overlay is gone.
