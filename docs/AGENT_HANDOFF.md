# AGENT_HANDOFF.md

**Purpose:** Single entry for a **new AI agent** taking over SeeLess AI Speech.  
**Baseline:** `0.9.12-FreePlan-Stable-Release-OK` · versionCode **40**  
**Source checkpoint name:** `0.9.12-FreePlan-Stable-Release-OK-Icon2-v1`  
**Last updated:** 2026-11-29  
**Scope:** Documentation handoff only — product code not changed by this doc pass.

---

## 1. Read order (mandatory)

1. `AGENTS.md` — operating rules, gates, one active implementer  
2. **This file** (`docs/AGENT_HANDOFF.md`)  
3. `AI_CONTEXT.md` — identity, architecture summary, documentation map  
4. `docs/PROJECT_STATE.md` — current reality  
5. `docs/TASK_QUEUE.md` — open work  
6. `docs/ARCHITECTURE.md` (canonical medium SOT, source-aligned) + feature/state docs **as needed**  
   - Long-form twin (same 0.9.12 truth): `docs/ARCHITECTURE-old-chatGPT-initial.md`  
7. **Inspect source** under `android/` before claiming architecture  

**Conflict rule:** If docs and source disagree → **source is truth**; update docs after verification. Never invent PASS for APK_BUILD or DEVICE_TEST without Mac / Xiaomi evidence.

---

## 2. What this product is

- **Package:** `com.seeless.ai.speech`  
- **Role:** AI Text-to-Speech **layer** for Android (orchestrator), not a full assistant or note app.  
- **Core loop:** explicit capture → ActiveText → Smart Bubble/Sidebar → PlaybackController → Android TTS.  
- **Not in product:** History library, guaranteed background clipboard daemon, Accessibility capture for clipboard, Play Billing (UI/DEV only so far).

---

## 3. Current gates (do not collapse)

| Gate | Status |
|------|--------|
| SOURCE | PASS (static; aligned docs checkpoint) |
| PREBUILD | ENV_UNAVAILABLE in constrained Sandbox |
| APK_BUILD | NOT_RUN on full current tree — needs Mac `./gradlew :app:assembleDebug` |
| DEVICE_TEST | NOT_STARTED for full 0.9.12 tree |
| Google Play published | **NO** |

Stable **source** baseline ≠ APK verified ≠ device-tested ≠ store live.

---

## 4. Architecture locks (do not regress)

- Focused `ClipboardCaptureActivity` is the reliable clipboard **read** path.  
- Bubble **primary tap** = Capture + Speak — **not** Pause/Resume.  
- AutoSpeak = **best-effort** only.  
- DockRestore, `HIT_PADDING_DP=28`, no `FLAG_LAYOUT_NO_LIMITS`.  
- Expand Features Menu **slot order** locked (incomplete items may be hidden by flag, not deleted from contract).  
- Provider apps own voice packs; SeeLess selects engine.  
- Adaptive launcher icon: **v5 construction** (inset FG ~66/108, BG `#7024C7`); master **filenames** stable; **artwork content** = ICON2 (Icon2-v1).  
- Themes: System / Light / Dark / Pure Dark; **Custom Background** = DEV-only Dark bg HEX override.  
- UI freeze after 0.9.12: changes only for bugs, release blockers, store policy, critical a11y.

---

## 5. Immediate next work (for Human + next agent)

1. Mac APK_BUILD on current tree.  
2. Xiaomi full regression (capture, Bubble/Sidebar, themes, icon, TTS).  
3. Play Store readiness execution (privacy URL, listing, signing, AAB) — see `docs/PLAY_STORE_READINESS.md`.  
4. Do **not** start cosmetic redesign or Bubble↔Sidebar gesture without Product Owner decision.

Detail queue: `docs/TASK_QUEUE.md`.

---

## 6. Checkpoints & Drive

- Project Drive folder: SeeLess-AI-Speech (account linked in project memory).  
- Prefer latest full source ZIP named for the active checkpoint; do not code from older Phase 7 / 0.8.x / 0.9.11 ZIPs.  
- After significant source/docs work: verify → versioned ZIP → upload Drive → report (workflow in `AGENTS.md` / project convention).

---

## 7. Docs that are historical vs current

| Treat as **current** | Treat as **historical / do not override current** |
|----------------------|-----------------------------------------------------|
| PROJECT_STATE, TASK_QUEUE, CHANGELOG head, AGENT_HANDOFF | Older phase narratives inside CHANGELOG historical appendix |
| ARCHITECTURE + FEATURES + STATE_MACHINE (verify vs source) | Chat memory claiming Phase 7 “next” or Bubble tap = Pause |
| ICON_GUIDELINE launcher section + CHANGELOG Icon2-v1 | Assumption that v5 PNG bytes are still the only approved art |

---

**Handoff complete when:** a new agent can implement the next TASK_QUEUE item using only the repository, without chat history.
