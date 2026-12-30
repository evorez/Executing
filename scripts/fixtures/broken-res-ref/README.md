# Fixture: broken resource reference

Never compiled, never shipped, not part of `app/`. `app/src/main/java/.../Fixture.kt` references
`R.string.a11y_clsoe` while `app/src/main/res/values/strings.xml` defines `a11y_close`.

Used by `python3 scripts/test_skills_run.py` and by the end-to-end demo:

```bash
cp -r scripts/fixtures/broken-res-ref /tmp/broken-res-ref
python3 scripts/skills_run.py \
  --task "broken string resource reference in a composable" \
  --paths /tmp/broken-res-ref/app/src/main/java/in/evorez/executing/Fixture.kt \
  --repo-root /tmp/broken-res-ref --auto-repair \
  --checkpoint docs/evidence/pipeline-demo-fixture.json
```

The copy is what gets edited; this directory stays broken on purpose so the proof can be re-run.
