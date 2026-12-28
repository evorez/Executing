# 21 — Translation batches 2 and 3, and a new audit check

Date: 2026-12-24 · Branch `arena/c10a585d-executing` · Not pushed.

## Coverage

| | Keys covered (per language) | % of 1,539 |
|---|---|---|
| Before today | 132 | 8% |
| After widget/shortcut/a11y batch | 223 | 15% |
| After cloud backup strings | 243 | 16% |
| After UI batch 3 | **303** | **19%** |

Hindi, Urdu and Russian are always added together — no language is allowed to trail.

## New audit check F — format-specifier parity

`scripts/audit.py` now compares, for every translated key, the set of `%1$d`, `%2$s`-style
specifiers against the English original. A dropped `%1$d` is a `Resources$NotFoundException` or a
crash at runtime, not a cosmetic slip, so this runs over every key in every locale instead of
sampling.

Current result: **0 mismatches** across hi, ur and ru. The check now also fails the audit exit
code, so a bad translation cannot slide through unnoticed.

## Why translations and not Kotlin this round

The remaining hardcoded-copy sites are enum labels in `widget/LauncherWidgetModels.kt` (51) and
catalog copy in `domain/engine/` (28 + 25 + 9 + 9 + 5). Converting those means changing property
types and every consumer, and no Gradle build can run in this environment — a missed consumer
would be a compile error I could not see. Strings.xml work is verified by a parser on every edit,
so that is where the safe progress is until a build is available.

## Plan B

If a translation reads badly on a device, the key can be blanked in that locale only and Android
falls back to the English string — no code change, no crash. The checklist records coverage per
batch so a half-finished language is always visible instead of looking done.
