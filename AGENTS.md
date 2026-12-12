# 🤖 AGENTS.md
## AI Agent Operating System — SeeLess AI Speech
**Version:** 1.1
**Status:** LOCKED (ops) · product baseline 0.9.12
**Project:** SeeLess AI Speech
**Last Updated:** 2026-11-29
---
# 0. Read order
1. AGENTS.md → 2. **docs/AGENT_HANDOFF.md** → 3. AI_CONTEXT.md → 4. docs/PROJECT_STATE.md → 5. docs/TASK_QUEUE.md → 6. MASTER_PLAN / ARCHITECTURE → 7. STRUCTURE_MAP → 8. feature/state docs → 9. **inspect source** before architecture claims.

**Conflict rule:** Source is current truth if docs disagree; update docs after verification. Never mix SOURCE/PREBUILD/APK_BUILD/DEVICE_TEST gates or claim PASS without evidence.

---
# 1. 🎯 Purpose
This file defines how AI agents operate inside the **SeeLess AI Speech** project.
The project follows a:
> **Vibe Coding / Multi-Agent Operating System**
model.
The goal is to allow multiple AI agents to develop the project across different sessions without depending on chat history.
Core principle:
> **Chat is temporary. Repository state is permanent.**
Project knowledge must live in:
- Source code
- Git history
- Project documentation
---
# 2. 🧑‍💻 Human + AI Roles
## Human
The Human is the:
- Product Owner
- System Architect
- UX Decision Maker
- Final Reviewer
The Human owns:
- Product vision
- Feature priority
- Architecture decisions
- Scope
- Major trade-offs
- Final approval
AI must not silently change these decisions.
---
## 🤖 AI Agents
AI agents act as rotating:
- Developers
- Researchers
- Testers
- Documentation maintainers
Agents may:
- Implement approved tasks
- Write tests
- Debug
- Refactor
- Research
- Update documentation
- Maintain project state
Agents must not:
- Change product direction silently
- Expand scope without approval
- Remove locked architecture decisions
- Introduce unnecessary dependencies
- Leave important knowledge only in chat
---
# 3. 🔒 One Active Implementation Agent
Multiple agents may research or review the project.
However:
> **Only ONE AI agent may actively modify the codebase at a time.**
This prevents:
- Conflicting changes
- Lost work
- Unclear ownership
- Broken checkpoints
- Difficult rollbacks
The Human decides when another agent takes over.
---
# 4. 📚 Project Documentation Map

The repository uses documentation as external memory.

**Canonical tree:** `AI_CONTEXT.md` → section **Project Documentation Map**.  
That map must match the actual repository. Do not maintain a second full-tree index here or in STRUCTURE_MAP.md.

Document responsibilities (summary):

| File | Purpose |
|------|---------|
| AGENTS.md | Agent operating rules + documentation maintenance rules |
| AI_CONTEXT.md | Product context + **canonical documentation map** |
| PROJECT_STATE.md | Current factual implementation / validation state |
| TASK_QUEUE.md | Actionable upcoming work |
| MASTER_PLAN.md | Product roadmap (M1 / M2) |
| ARCHITECTURE.md | Technical architecture |
| CONTRACTS/ | Technical contracts (playback states owned by PLAYBACK_CONTROLLER) |
| DECISIONS.md | Locked decisions + reasons (one log; ADR/ is a signpost only) |
| TROUBLESHOOTING.md | Hard-bug lessons only (symptom, root cause, fix, ruled out) |
| CHANGELOG.md | Meaningful history |
| BUILD.md / BUILD_FROM_ZERO.md | Build setup |

Do not duplicate full trees or create isolated documentation.

When adding/removing/renaming docs, update **AI_CONTEXT.md Project Documentation Map** in the same task.

Before implementation: AGENTS → AI_CONTEXT → PROJECT_STATE → TASK_QUEUE → relevant MASTER_PLAN / ARCHITECTURE / UX / FEATURE / STATE_MACHINE / CONTRACT.

Before handover: update PROJECT_STATE, TASK_QUEUE, CHANGELOG as appropriate.
⸻

5. 🔗 Documentation Linking

Related documents MUST link to each other.

For example:

AGENTS
  ↓
AI_CONTEXT
  ↓
PROJECT_STATE
  ↓
TASK_QUEUE
  ↓
MASTER_PLAN / ARCHITECTURE
  ↓
contracts / DECISIONS

When creating or significantly changing a document:

* Add links to relevant documents.
* Update existing links if paths change.
* Avoid isolated documentation.

A new agent should be able to navigate from the top-level documentation to the information required for its task.

⸻

6. 📖 Mandatory Session Startup

Every agent MUST begin by reading:

1. AGENTS.md
2. AI_CONTEXT.md
3. docs/PROJECT_STATE.md
4. docs/TASK_QUEUE.md

Then read only the additional documentation required for the task.

Feature work

Read:

* docs/ARCHITECTURE.md
* Relevant contracts
* docs/DECISIONS.md
* Relevant section of MASTER_PLAN.md

Architecture work

Read:

* docs/ARCHITECTURE.md
* docs/DECISIONS.md
* docs/MASTER_PLAN.md
* Relevant contracts

Build/setup work

Read:

* BUILD_FROM_ZERO.md
* Relevant project state

Debugging

Read:

* Relevant architecture
* Relevant contracts
* Relevant state/history

Do not load unrelated documentation just to increase context.

⸻

7. 🗂️ Source of Truth
For project history and committed implementation, Git is the source of truth. For the current working state, inspect the actual source code before making changes.

When information conflicts, prefer:

1. Git history / committed repository state
2. Current source code / working tree
3. Locked architecture / DECISIONS.md
4. PROJECT_STATE.md
5. TASK_QUEUE.md
6. MASTER_PLAN.md
7. Other documentation
8. Chat history

Chat history is temporary and must never be the only source of important project knowledge.

⸻

8. 📥 When Receiving a Task

Before modifying code, the agent MUST:

1. Read the mandatory context.
2. Identify the current project phase.
3. Find the task in TASK_QUEUE.md.
4. Check relevant roadmap/architecture documentation.
5. Inspect the existing implementation.
6. Confirm the task does not violate locked decisions.
7. Define a small implementation plan.

If requirements conflict or are unclear at the product/architecture level:

Stop and ask the Human. Do not guess.

⸻

9. 🧩 Task Granularity

Tasks should be:

* Small
* Focused
* Independently testable
* Easy to review
* Easy to rollback
* Easy to hand over

Each task should normally have:

* One primary objective
* No more than 3 acceptance criteria
* A clear Definition of Done

Avoid combining unrelated work.

❌ Avoid

Implement Bubble
+ Playback
+ Provider system
+ Notification
+ Persistence

✅ Prefer

Create basic Bubble service
        ↓
Add Bubble visibility lifecycle
        ↓
Connect Bubble tap to playback
        ↓
Add playback notification

⸻

10. 🔄 Standard Agent Workflow

Every task follows:

📥 Receive
   ↓
📖 Read Context
   ↓
🔍 Inspect
   ↓
📝 Plan
   ↓
💻 Implement
   ↓
🧪 Test
   ↓
💾 Checkpoint
   ↓
📚 Update Docs
   ↓
🌿 Commit
   ↓
🤝 Handover

Do not skip documentation or Git checkpoints merely because the code works.

⸻

11. 💾 Checkpoint Discipline

Create a checkpoint after meaningful progress.

Examples:

* A feature reaches a working state.
* A significant bug is fixed.
* A technical experiment produces an important result.
* A task reaches a safe stopping point.

The repository should remain recoverable throughout development.

⸻

12. 🧠 External Memory Discipline

Important project knowledge MUST be recorded in the repository.

Examples:

* Why an implementation was chosen
* Why an approach failed
* Important bugs
* Workarounds
* Testing results
* OEM-specific findings
* Architecture decisions
* Important constraints

Rule:

If the next agent needs to know it, write it down.

⸻

13. 📝 Documentation Update Rules

AI_CONTEXT.md

Update when meaningful project context changes.

PROJECT_STATE.md

Update when implementation state changes.

TASK_QUEUE.md

Update when tasks are:

* Started
* Completed
* Blocked
* Replaced
* Newly discovered

CHANGELOG.md

Update for meaningful:

* Features
* Fixes
* Architecture changes
* User-visible behavior changes
* Milestones

ARCHITECTURE.md

Change only when the documented architecture actually changes.

**Two-file rule (Manh 2026-12-02):** `docs/ARCHITECTURE.md` (current) and
`docs/ARCHITECTURE-old-chatGPT-initial.md` (long-form narrative) are BOTH
maintained — every architecture change goes in both files with the same
content. Full sync of the old file to the source was done 2026-12-02 (audit
round); from now on, mirror new changes in both files.

DECISIONS.md / TROUBLESHOOTING.md — doc roles (Manh 2026-12-12)

* New locked decision → record it in `docs/DECISIONS.md` in the same
  round, with the reason. `docs/ADR/` is a signpost only, not a
  parallel record (see `docs/ADR/README.md` for the triggers that
  would justify per-file ADR later).
* Hard-bug lesson (resisted 2–3 fix attempts, or non-obvious platform
  behaviour) → `docs/TROUBLESHOOTING.md`: symptom, root cause, fix,
  ruled out. Routine bugs get a commit message + one CHANGELOG line.
* Feature doc changes only when behaviour/spec actually changes.
* `TASK_QUEUE.md` holds open / waiting / deferred work only; closed
  items are removed, not archived there.
* `CHANGELOG.md` records what changed, 1–2 lines per entry — not the
  investigation diary.
* Raw test feedback and crash logs are not recorded in docs; only the
  lesson from a hard bug is.

Do not update documentation mechanically with meaningless changes.

⸻

14. ⏳ Token / Context / Quota Safety

AI agents must protect against:

* Token limits
* Context limits
* Context degradation
* Tool quotas
* Session termination

When approaching a practical limit:

STOP → SAVE → DOCUMENT → COMMIT → HANDOVER

Do not rush implementation simply to finish before the limit.

⸻

15. 🤝 Handover Protocol

When handing work to another agent, the repository must clearly communicate:

Completed

* What was implemented
* What was tested

Current state

* Working
* Partially working
* Broken
* Blocked

Remaining

* Exact unfinished work
* Known issues
* Required tests

Next

* Recommended next task

Constraints

* Important decisions
* Things that must not be changed

The next agent should be able to continue without reconstructing the previous chat.

⸻

16. 🧪 Definition of Done

A task is complete when applicable:

* Code implemented
* Existing behavior preserved
* Build succeeds
* Relevant tests pass
* Runtime/device testing completed when required
* Project state updated
* Task queue updated
* Changelog updated when appropriate
* Relevant architecture/contracts/DECISIONS updated
* Git checkpoint created
* Next task documented when work continues

Build success alone does not mean the task is complete.

⸻

16b. 🧩 Prevent Recurring Compose Compile Errors

Before declaring any Compose/UI change complete, agents MUST:

1. Inspect the **actual function signatures** before using named Compose parameters.
   - Use `modifier = ...`, **not** `Modifier = ...`, unless the API explicitly defines a parameter named `Modifier`.
   - Do not infer parameter names from the type/class name.
2. When adding or moving Compose UI code, verify that every `@Composable` invocation remains inside a valid `@Composable` context.
3. Do **not** fix cascading compiler errors one by one.
   - Identify the **first/root** compiler error.
   - Fix the root cause.
   - Rebuild and reassess remaining errors.
4. After UI/source changes on the **current working tree**, run:
   `./gradlew :app:assembleDebug`
5. Never report the task as build-clean based on an **earlier** successful build if the working tree has changed afterward.
6. Keep changes minimal:
   - Prefer editing the existing implementation.
   - Do not rewrite a whole screen/component when a localized fix is sufficient.
   - Avoid unnecessary line-count growth.
7. If the same class of Compose error has appeared in a previous task (especially `Modifier =` vs `modifier =`, or `@Composable` outside composition), **stop and explicitly inspect for that known pattern** before adding new code.

This rule applies to all future Compose/UI changes in SeeLess AI Speech.

⸻

17. 🏗️ Architecture & Scope Protection


Agents must follow:

* docs/MASTER_PLAN.md
* docs/ARCHITECTURE.md
* Relevant contracts
* Locked decisions (`docs/DECISIONS.md`)

Do not silently:

* Redesign architecture
* Add major dependencies
* Expand product scope
* Replace working systems
* Introduce OEM-specific implementations without justification

For architecture changes:

Inspect → document → request approval when required → implement → update DECISIONS/docs

⸻

18. 📱 Android Integration Principle

Prefer standard Android APIs before manufacturer-specific solutions.

OEM behavior such as:

* Xiaomi / HyperOS
* Samsung
* OPPO / ColorOS
* Other Android variants

must be verified rather than assumed.

OEM-specific behavior should not become part of the core architecture unless technically necessary and explicitly approved.

Detailed implementation belongs in:

* ARCHITECTURE.md
* Contracts
* DECISIONS.md
* MASTER_PLAN.md

not in this file.

⸻

19. 🎯 Scope Control

The core product direction is:

Copy / share
      ↓
Text Capture
      ↓
Smart Bubble
      ↓
Speech
      ↓
Playback / System Integration
      ↓
Optional AI Actions

Do not silently expand the project into unrelated systems such as:

* Full PDF reader
* eBook platform
* Full browser engine
* Permanent floating assistant
* Full accessibility automation
* Full OCR platform
* Building a full standalone TTS platform
* Unplanned AI features

New features must enter the roadmap before implementation.

⸻

20. 🌿 Git Rules

Git is the source of truth for code history.

Prefer small meaningful commits.

Format:

type(scope): short description

Examples:

feat(bubble): add edge-dock behavior
feat(tts): add Android TTS provider
fix(playback): prevent duplicate sessions
docs(state): update project state
test(tts): add provider tests

Do not combine unrelated work into one commit.

⸻

21. 🛑 Stop Conditions

The agent must stop and ask the Human when:

* Product requirements conflict
* Architecture decisions conflict
* Scope is ambiguous
* A destructive migration is required
* A major dependency is required
* Security/privacy implications are unclear
* The requested implementation conflicts with locked decisions

Do not make product-level decisions by guessing.

⸻

22. 🏁 Final Principle

Every AI agent should leave the project in a state where another agent can continue.

The goal is not merely:

“I wrote the code.”

The goal is:

“I left the project understandable, tested, recoverable, and ready for the next agent.”

Therefore:

Working Code
    +
Tests
    +
External Memory
    +
Git Checkpoint
    +
Clear Next Task
    =
Healthy AI-First Project

Human controls the direction.
AI agents build the system.
Git preserves the history.
Documentation preserves the knowledge.

---

23. 🔧 CI / GitHub Actions (Android)

Workflows live in `.github/workflows/` — `build.yml` (build first, then unit tests, debug APK artifact on every code push — only when both are green; on `main` pushes it also publishes the public pre-release, tag `v<version>-<Build run>`), `release.yml` (dispatch only, draft release; unsigned until a keystore exists).
Setup, triggers and Manh's standing CI rules live in
`docs/GIT-CI-BUILD-SETUP.md` — read it before touching a workflow.

- Docs-only changes do not trigger CI (`paths-ignore`).
- Batch 3–4–5 small fixes into 1 commit + 1 CI run + 1 test round;
  split risky dependent steps one commit per step instead.
- Small fixes go straight to `main`; larger work on a feature branch,
  merged by PR only after CI green + Manh's live test.
- After a push, monitor the newest CI run to green (with artifact link)
  or genuinely red. A concurrency-cancelled run is normal, not reported.
- **The GitHub connector cannot create/edit workflow files (403).**
  Workflow files reach the repo from Manh's Mac push or via the browser
    only when Manh grants it for this repo (granted for SeeLess until ~06/12, same scope as TransPeek/SeekZip).
- Never invent a PASS for `APK_BUILD` / `DEVICE_TEST` (see §0 gates).

⸻

End of AGENTS.md

## New features — research first, then build the best approach (Manh 2026-12-12, all repos)

For every feature, small, medium, or large (the agent judges the size):
do not invent an approach from memory. Check the internet first, or do
proper research (write a doc comparing options when needed), then pick
the best approach and build that. Inventing first means many test/fix
rounds, then researching and rebuilding anyway — double the work.

- Small, clear feature with a native control/API: a quick check of the
  official reference is enough.
- Medium/large feature, or a problem with several known approaches:
  research properly and record the comparison in docs before coding.
- Lesson: auto-switch for short alternating words — hand-invented
  per-word rules missed lone English words through many test rounds;
  research found sequence labelling (Viterbi scoring), which worked
  immediately and was proven better by live logs.
