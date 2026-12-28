# AGENTS.md

This repository's agent rules live in two files. Read both before changing anything.

1. **`EXECUTION_PIPELINE.md`** — the process every substantial task follows: UNDERSTAND →
   SELECT METHOD → ANALYZE → EXECUTE → INDEPENDENT REVIEW → VERIFY → DECISION LOOP, ending in
   either ✅✅✅ VERIFIED with evidence or ❌❌❌ FAILED/BLOCKED. No fake completion.
2. **`CLAUDE.md`** — the routing layer: which of the four pillar skills
   (`executing-design-system`, `executing-data-safety`, `executing-performance`,
   `executing-release-quality`) to load for a task, the non-negotiable rules, the measured quality
   bar, and what "done" means numerically.

Quick rules that are not negotiable:

- Account is mandatory; sign-out is a lockdown. No guest mode, no account switcher.
- Never report a backup as `SYNCED` without a confirmed upload.
- No `fallbackToDestructiveMigration`; migrations are explicit and release-blocking.
- Never restyle `ui/theme/**` or `ui/navigation/LiquidGlass*`; edition identity is the product.
- Never disable lint, a test or a check to obtain a green build.
- No push, force-push, merge or release without the owner's explicit permission.

`docs/ROADMAP-CHECKLIST.md` is the only task list. Tick an item only with a commit hash and
evidence next to it.
