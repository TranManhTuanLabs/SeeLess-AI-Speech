# ADR Directory — signpost only

**Project:** SeeLess AI Speech
**Last Updated:** 2026-12-12

> **Decisions are recorded in [`../DECISIONS.md`](../DECISIONS.md), not
> here.** This folder is kept as a reference for big-project ADR
> (Architecture Decision Record) practice and as a signpost, so a new
> agent does not start a parallel decision record. Do not add ADR
> files while this policy stands.

## Current policy (Manh, 2026-12-12)

All three TransPeek-family repos record locked decisions in one
`docs/DECISIONS.md`. The project is still small (one human + AI), and
its decisions cover product and UX as well as architecture, so a
single searchable log beats one file per decision.

Switch to per-file ADR only when a real trigger appears:

1. Many people review decisions together, or
2. `DECISIONS.md` grows too long to search comfortably, or
3. An architecture decision is disputed and needs its own record.

Then split the large entries into numbered ADR files here and turn
`DECISIONS.md` into the index. Nothing is lost by waiting: entries
already record context, rejected options, and revisit conditions.

## History — DOC-023 conclusion (2026-09-07, summarised)

The original ADR policy (2026-09-07) concluded **no ADR files were
required at that time**: provider-first speech, AI/Speech separation,
ActiveText (no History), Smart Bubble contextual lifecycle,
PlaybackController boundary, and clipboard-first capture were already
recorded in `ARCHITECTURE.md`, `AI_CONTEXT.md`, and `MASTER_PLAN.md`,
and parallel ADRs would only duplicate locked content. That
conclusion held — this folder stayed empty — and the 2026-12-12
policy above now gives those decisions one home in `DECISIONS.md`.

## Links

- [Decisions](../DECISIONS.md)
- [Troubleshooting](../TROUBLESHOOTING.md)
- [Architecture](../ARCHITECTURE.md)
