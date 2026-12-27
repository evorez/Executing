# Executing — agent guide

Android productivity app, single module, Kotlin + Jetpack Compose. Six visual editions
(Neon, Lumina, Aura, Mochi, Vertex, Classic), local-first (Room + DataStore), optional Google
Drive backup, Google Play Billing. 284 Kotlin files / ~196k lines.

Read this file before touching code. It is the routing layer: which skill to load, which rules are
non-negotiable, and what "done" means numerically.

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

## Skill routing

Only load what the task needs (Anthropic progressive disclosure). Paths are `.claude/skills/<name>/`.

| Task | Skills to load first |
|---|---|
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
3. `footgun-scan` on changed files — every hit triaged, dismissals written down.
4. CI: `guard-compile` green. Only then say "done".

Preflight is deliberately **delta-based** for the debt metrics: touching a file does not make
you responsible for its pre-existing unkeyed `items(` or `!!`. It only fails on new ones.
