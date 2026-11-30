# ADR Directory

**Project:** SeeLess AI Speech  
**Last Updated:** 2026-09-07

## ADR Policy

Create an Architecture Decision Record only when:

1. A significant architectural or product decision needs historical recording, and
2. The decision is not already sufficiently captured in locked architecture/docs, and
3. Future agents would genuinely benefit from knowing *why* the decision was made.

Do **not** create ADRs merely to fill this directory.

## DOC-023 Conclusion (Documentation Foundation)

After reviewing the locked foundation and the drafted Documentation Foundation set:

**No ADR files are required at this time.**

Rationale:

- Provider-first speech, AI/Speech separation, ActiveText (no History), Smart Bubble contextual lifecycle, PlaybackController boundary, and clipboard-first capture are already recorded in ARCHITECTURE.md, AI_CONTEXT.md, and MASTER_PLAN.md with clear intent.
- Creating parallel ADRs now would duplicate locked content without adding decision history value.
- When implementation surfaces a real trade-off (e.g. specific clipboard strategy under Android restrictions, OEM foreground rules, provider resolver policy), an ADR should be written *then*.

If a future change conflicts with locked architecture, write an ADR **before** changing the locked docs.
