# Executing — agent guide

Android productivity app, single module, Kotlin + Jetpack Compose. Six visual editions
(Neon, Lumina, Aura, Mochi, Vertex, Classic), local-first (Room + DataStore), optional Google
Drive backup, Google Play Billing. 284 Kotlin files / ~196k lines.

Read this file before touching code. It is the routing layer: which skill to load, which rules are
non-negotiable, and what "done" means numerically.

**Read `EXECUTION_PIPELINE.md` before every substantial task and follow it from UNDERSTAND to
VERIFIED.** It is the process; this file is the routing and the numbers; the pillar skills below are
the domain rules. How the pipeline binds here, without changing any of its steps:

| Pipeline step | What it means in this repo |
|---|---|
| SELECT METHOD | load one pillar skill + one official reference, not the catalogue |
| VERIFY | the compile proof is CI (`guard-compile`); this sandbox has no JDK |
| VERIFY | device-only checks are listed, never claimed as run |
| decision loop | pushing is the owner's call — unverified stays ❌, not "probably fine" |

## Mandatory pipeline — `.claude/skills/executing-pipeline/`

Load **`executing-pipeline` first on any substantial task.** It is the twelve-step loop; the other
175 skills are what it selects from. Three commands carry it, all dependency-free and deterministic:

```bash
python3 scripts/skills_route.py "<what you are about to do>" --paths <files you will touch>
python3 scripts/skills_verify.py --all --ci        # runs the gates below, reports what each proves
python3 scripts/skills_run.py --task "<do>" --paths <files> --checkpoint docs/evidence/<task>.json
```

`skills_run.py` executes the loop instead of describing it: route → load each `SKILL.md` (path,
sha256, headings recorded) → run the gates those skills call for → on failure capture the text,
re-route it, load the new skill, apply a **known-safe** repair, reverify. The checkpoint
(`docs/evidence/<task>.json`) is machine-readable and holds status, loaded skills, every gate exit
code, the failure signature, the corrections and the reverified result. Statuses: `passed`,
`recovered`, `needs_human`, `loop_prevented`; a repeated failure signature stops the loop instead of
retrying it. `--auto-repair` refuses to run against this repository — trials use
`scripts/fixtures/*` copied to `/tmp`. Proof: `python3 scripts/test_skills_run.py`, and the two
self-tests are gates themselves (`--gate router`, `--gate pipeline`).

A `UserPromptSubmit` hook (`.claude/settings.json` → `scripts/pipeline_hook.py`) routes a new prompt
before planning. `python3 scripts/pipeline_hook_verify.py` runs the configured command with the real
payload and checks the route and the exit code; **activation inside a live harness is unverified** —
no harness exists in this sandbox, and the script says so rather than claiming a fire. The live step
is two commands: run the session with `PIPELINE_HOOK_TRACE=1`, then
`python3 scripts/pipeline_hook_verify.py --expect-live` (exit 0 only once a `source: harness` fire is
recorded in `docs/evidence/hook-activation.jsonl`).

`bash scripts/recheck.sh` runs every gate, the three self-test suites and the hook wiring in one go.

**Contrast is arithmetic, not opinion.** `python3 scripts/contrast_audit.py` reads every edition
palette out of `AppearancePalette.kt` and checks the pairs that decide readability: the three text
tiers on every surface they sit on (WCAG AA 4.5:1), `onAccent` on `accent`, `accent` on `surface`
(3:1), the semantic colours as text, and surface-stack separation. Light and dark are treated
differently on purpose — a raised card in dark mode must be measurably lighter than the card beneath
it, while in light mode it stays white and takes depth from its shadow. `--write` records the current
failure count; the gate fails only when it rises. Protected editions are reported, never gated.

**Lumina and Mochi are frozen.** `python3 scripts/theme_integrity.py` fingerprints their owned screens,
their palette builders and every shared line that names them, and fails the `theme` gate on drift; the
only way past it is `--reaffirm "<reason>"`, which records the reason in
`docs/theme-integrity-baseline.json`. The same run measures whether the eligible editions still differ
on independent design dimensions (colour, alpha, radii, motion, nav container, owned screens,
geometry) and fails if the weakest pair collapses below the recorded floor. See
`docs/edition-design-matrix.md`.

**UI debt is measured, not guessed.** `python3 scripts/ui_audit.py` counts four things the compiler
cannot see — hardcoded English copy, raw `Color(0x…)` in chrome, interactive icon buttons under the
48dp touch target, and gradients fading to `Color.Transparent` — against
`docs/ui-audit-baseline.json`. The gate fails only when a count rises; pay the debt down with
`--write`. It never sees rendering: **no screenshot, no visual claim**.

### Agent-assisted recovery — `scripts/recovery.py`

Two mechanical repairs exist (one-typo resource reference, undefined string). Everything else now
ends at `agent_recovery` (exit 3) with a packet, not at `needs_human`:

```bash
python3 scripts/skills_run.py --resume docs/evidence/<task>.json --agent-fix fix.json
```

The packet holds the failure class, the real failing output, the skills already loaded and the ones
the failure routes to, the analysis commands that ran with their exit codes, the files and symbols
they touched, the official docs for that class, and what that class forbids. `fix.json` records
`justification`, `root_cause`, `files`, `research`, `evidence` **and the edit is audited against a
sha256 snapshot before verification**: a changed test, `.github/` file or gate script, an undeclared
change, a deletion, or a banned token (`fallbackToDestructiveMigration`, `@Ignore`, `@Suppress(`,
`continue-on-error: true`) is `refused_unsafe_fix` (exit 2) and the gates do not run.

Nine classes: `kotlin_compile`, `gradle_dependency`, `compose_ui`, `lifecycle_crash`, `unit_test`,
`resource`, `db_migration`, `performance`, `ci`. Two are proven end-to-end on fixtures
(`unit_test`, `db_migration`); the other seven are classification + probes only, because this sandbox
cannot compile Kotlin, resolve Gradle, run Room or drive a browser. The loop continues only while progress is measurable
(new signature, fewer failures); the same signature after a fix is `exhausted`, not a retry. Tests:
`python3 scripts/test_agent_recovery.py`. Evidence: `docs/evidence/agent-recovery-demo.log`.

```
Understand → Analyse → Inspect → Select skills → Read skills → Research (only if the repo cannot
answer) → Re-evaluate → Implement → Test → Verify
   ✅ → regression check → evidence (path:line) → complete
   ❌ → diagnose → question the assumption → re-route with the error text → research → re-implement
       → reverify
```

- **Read the routed SKILL.md files before writing code.** A route is advice; the skill is the rule.
- **Compilation is not functional success.** `skills_verify.py` proves consistency, never behaviour.
  Say which of JVM tests / emulator / device actually ran, and leave the rest unproven by name.
- **Failure re-routes, it does not retry.** `python3 scripts/skills_route.py "<the error text>"`, or
  let `skills_run.py` do it and read `loop_guard` in the checkpoint.
- **No fabricated evidence.** No exit code you did not see, no ✅ without a resolving `path:line`.
- The router's inventory test (`python3 scripts/test_skills_route.py`) fails on drift between
  `.claude/skills/README.md` and the 176 skills on disk. Keep both true.

## Commands

```bash
./gradlew :app:compileDebugKotlin          # fastest compile signal
./gradlew :app:testDebugUnitTest           # unit tests (Robolectric flakes → rerun once)
./gradlew :app:lintRelease                 # lint
python3 scripts/quality_bar.py             # the bar below, measured
python3 scripts/quality_bar.py --changed   # only files changed vs origin/main
```

No Android SDK in most agent sandboxes — the first real compile signal is CI (`guard-compile`, ~3 min).
**Job logs are not downloadable from the sandbox.** Read failures from check-run annotations instead:

```bash
id=$(gh api "repos/evorez/Executing/commits/$(git rev-parse HEAD)/check-runs" \
  --jq '.check_runs[] | select(.name=="compile_guard") | .id' | head -1)
gh api "repos/evorez/Executing/check-runs/$id/annotations" --jq '.[] | "\(.path):\(.start_line)  \(.message)"'
```

## Non-negotiable rules

1. **Never** restyle or rewrite `ui/theme/**` or the Liquid Glass navigation
   (`ui/navigation/LiquidGlass*`). Edition identities (Neon glow, Lumina pure black, Mochi curves,
   Aura gradients) are the product. Fix behaviour, not aesthetics.
2. **Never** apply a skill to `app/` as a bulk rewrite. `.claude/skills/**` is agent reference only.
3. Announce every edit before making it. Revert anything the user did not ask for.
4. If the user asks for a plan, deliver plan/checkboxes only — no code changes that turn.
5. `versionCode` / `versionName` only increase; update version-pinning tests in the same change.
6. Entitlements go through `EntitlementManager` and the resolved baseline. Never bypass it, never
   force `isLifetime`, never `!!` a `ProductDetails`, never cast a Compose context to `Activity`,
   never call `launchBillingFlow` while `!client.isReady`.
7. Never force-push. Never merge to `main` directly; releases go through the signed workflow.
8. Room: no `fallbackToDestructiveMigration`. Add explicit migrations in `DatabaseMigrations.kt`.

## Pillar skills — load these first for their domain

Four repo-specific skills own the four questions every change has to answer. They route into the
catalogue below; they do not replace it. Load one only when the task touches its domain.

| Pillar | Skill | Load when | Proof it demands |
|---|---|---|---|
| Design system | `.claude/skills/executing-design-system/` | any screen, component, token, colour, spacing, motion, glass, copy or a11y change | before/after screenshots (light + dark), tokens named, edition identity untouched |
| Data safety | `.claude/skills/executing-data-safety/` | Room, migration, backup/restore, Drive, WorkManager, account or sign-out, encryption | `migration_audit.py` exit 0, error→status matrix, wrong-account check |
| Performance | `.claude/skills/executing-performance/` | slow or janky screen, blur/glass, startup, large list, memory, APK size | before/after number from a named device and method |
| Release quality | `.claude/skills/executing-release-quality/` | before anything is called done, CI, billing, i18n/RTL, accessibility, QA, release | checks green **and** checklist ticked with a commit hash + evidence |

Routing rules:

1. A change that touches user data loads `executing-data-safety` **before** anything else. Wrong
   data outranks fast UI and pretty UI, always.
2. A purely visual change never loads data-safety; a data change never loads design-system. If a
   task seems to need both, it is two changes.
3. Each pillar lists its official references with a "read it when" column. Open the one the task
   needs; never load the whole list into context "for safety".
4. A change that is about to ship also loads `executing-release-quality`, even if it started in
   another pillar.
5. Editing these four skills is docs-only work: **no source change, no dependency bump, no push,
   no release** in the same turn. The roadmap, account policy (account mandatory, sign-out =
   lockdown) and existing user data are preserved as they are.

## Skill routing

Check the pillar table above first; the catalogue below is the tooling a pillar reaches for.
Only load what the task needs (Anthropic progressive disclosure). Paths are `.claude/skills/<name>/`.

| Task | Skills to load first |
|---|---|
| Any substantial task | `executing-pipeline` first, then the rows below |
| Plan / spec a roadmap item | `to-spec` → `planning-and-task-breakdown` → `to-tickets` → `sharpen` |
| Write or change Kotlin/Compose | `android-viewmodel` · `compose-component-design` · `compose-state-and-effects` · `kotlin-control-flow` |
| Screen layout or motion | `mobile-android-design` · `android-design-guidelines` · `compose-animations` · `animate` |
| Slow, janky or flashing UI | `compose-performance-audit` · `banes-compose-performance` · `debugging-recompositions` · `optimizing-lazy-layouts` |
| Split god classes | `codebase-design` · `improve-codebase-architecture` · `android-architecture` · `android-data-layer` |
| Review a diff | `code-review` · `code-review-and-quality` · `reviewing-changes` · `footgun-scan` |
| Gradle / build / R8 | `android-gradle-logic` · `gradle-build-performance` · `r8-analyzer` · `configuring-r8-for-compose` |
| Tests | `android-testing` · `compose-ui-testing-patterns` · `test-driven-development` · `flake-triage` |
| Billing | `play-billing-library-version-upgrade` · `play-policy-insights` · `security-and-hardening` |
| CI / release | `ci-cd-and-automation` · `github-actions` · `gha-security-review` · `shipping-and-launch` |
| Android version bump | `agp-9-upgrade` · `play-policy-insights` · `android-coroutines` |
| Bug report | `diagnosing-bugs` · `find-bugs` · `debugging-and-error-recovery` |

`footgun-scan` runs a real scanner: `python3 .claude/skills/footgun-scan/scripts/scan.py --all app/src/main/java`.
Every hit needs triage — a `likely` hit is wrong unless the trap's exception applies.

## Quality bar (measured, not vibes)

Baseline 2026-12-24. `scripts/quality_bar.py` reproduces these numbers.

| Metric | Baseline | Rule for new code |
|---|---|---|
| Files > 800 lines | 80 | no new file above 800; split when you touch one |
| `!!` in source | 27 | zero new in backup / restore / onboarding / billing |
| `runCatching` without `onFailure` | 735 vs 63 | every destructive op must surface failure |
| Lazy `items(` without `key` | 10 | zero new |
| Hardcoded `Text("…")` | 153 (was 1,234) | new user-facing copy goes through `stringResource` |
| Hardcoded `contentDescription = "…"` | 31 | zero new — use `stringResource(R.string.a11y_*)` |
| `@Preview` coverage | 15 (design system, all editions) | every new screen ships one |
| Raw `Color(0x…)` outside `ui/theme` | 1,194 | chrome uses tokens; edition **art** may stay raw |
| Gradient stop at `Color.Transparent` | 0 (was 20) | never — fade to the same hue at `alpha = 0f` |
| `System.currentTimeMillis()` in `ui/` | 68 | zero new; take time from state or `ExecutingClock` |
| Gradle config cache / caching / parallel | off | now on (see `gradle.properties`) |

## Do not "fix" these

Themes and design tokens · edition art files (`Neon/Lumina/Aura/Mochi/Vertex*Visuals.kt`) ·
Room schema or migrations that already pass · `SELECT *` in DAOs · modularising into 20+ Gradle
modules · adding Hilt/Koin · rewriting the 561 existing unit tests · batch-removing every `!!`.

## Accessibility and copy

TalkBack labels are user-facing copy: `contentDescription = stringResource(R.string.a11y_*)`,
never an English literal. `scripts/extract_a11y_strings.py` moves literals out of Kotlin and
is idempotent, but it **skips `semantics { }` / `clearAndSetSemantics { }` blocks on purpose** —
those lambdas are not `@Composable`, so `stringResource` cannot be called inside them. When a
label is needed there, hoist `val label = stringResource(...)` into the composable first.

Visible copy follows the same seam: `scripts/extract_ui_strings.py` rewrites
`Text("…")` / `Text(text = "…")` to `stringResource(R.string.ui_*)` and reuses an
existing resource when the value already has one. 1,641 call sites went through it;
what it deliberately leaves behind is string templates (`$…`, 589), one- or
two-character literals (44) and text drawn with `Canvas`/`Paint` outside
composition (35, e.g. share-card generators) — those need plurals or a `Context`,
which is human work, not a rewrite.
`contentDescription = null` is correct for purely decorative art and stays as is.

## Score (arithmetic, not adjectives)

`python3 scripts/scorecard.py --gaps` scores eight axes from source with stated
best/worst anchors and prints the points each indicator loses.
`--root /tmp/nia --compare` re-reads the same instrument against nowinandroid,
which scores 7.2 - that is the ceiling a real app reaches, so "10/10" means
"beat the reference on every axis", not a number anyone ships. Quote that table
instead of a raw number; the overall figure is meaningless without the shortfall
list next to it. Anchors are where the argument should happen: if you think an
axis is mispriced, change the anchor in the script and say why.

## Verification before claiming done

1. `python3 scripts/preflight.py` — local gate: brace/paren balance (string literals stripped
   first, so regex text cannot fake an imbalance), references to symbols the diff deleted,
   duplicate declarations, new `!!` in critical paths, new unkeyed lazy `items(`, new
   colour→`Color.Transparent` gradient stops, plus the quality bar. Push only on `PASS`.
2. `python3 scripts/quality_bar.py` — no metric above its baseline (ratchet down when you improve one).
3. `python3 scripts/strings_audit.py` — strings only, but it is cheap: XML parse, duplicate keys,
   unescaped apostrophes/ampersands, untrimmed whitespace, placeholder parity, call-site arity,
   coverage per locale, Urdu bidi edges. Exit 0 or the strings are not done.
4. `footgun-scan` on changed files — every hit triaged, dismissals written down.
5. CI: `guard-compile` green. Only then say "done".

Preflight is deliberately **delta-based** for the debt metrics: touching a file does not make
you responsible for its pre-existing unkeyed `items(` or `!!`. It only fails on new ones.
