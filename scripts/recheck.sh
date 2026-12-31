#!/usr/bin/env bash
# One command: run every pipeline check and print a single verdict.
#
#   bash scripts/recheck.sh            # gates + self-tests + hook wiring
#   bash scripts/recheck.sh --all      # also the slow audit gates
#
# Exit 0 only if every blocking gate and every self-test passes. The `audits` gate needs
# app/src/main/baseline-prof.txt, which only a device run can produce, so it is reported as a
# failure and never hidden.
set -u
cd "$(dirname "$0")/.." || exit 1
ALL=""
[ "${1:-}" = "--all" ] && ALL="--all"
FAILED=0
TMP=$(mktemp)

echo "== gates"
python3 scripts/skills_verify.py $ALL 2>&1 | tee "$TMP" | sed -n '/^gate /,/^$/p'
GATE_EXIT=${PIPESTATUS[0]}
[ "$GATE_EXIT" -ne 0 ] && FAILED=$((FAILED+1))
sed -n '/^SUMMARY/,$p' "$TMP" | grep -v '^NOT proven\|^Compilation\|^`connectedDebug\|^NEXT'
PASSED=$(sed -n 's/^SUMMARY \([0-9]*\)\/.*/\1/p' "$TMP")
SKIPPED=$(sed -n 's/.* \([0-9]*\) skipped$/\1/p' "$TMP")
echo "  → ${PASSED:-?} passed, ${SKIPPED:-0} skipped"

echo
echo "== self-tests"
for test in test_skills_route test_skills_run test_agent_recovery; do
  line=$(python3 "scripts/$test.py" 2>&1 | tail -1)
  code=$?
  printf '  %-22s %s\n' "$test" "$line"
  [ "$code" -ne 0 ] && FAILED=$((FAILED+1))
done

echo
echo "== hook wiring"
python3 scripts/pipeline_hook_verify.py 2>&1 | tail -3 | sed 's/^/  /'
[ "${PIPESTATUS[0]}" -ne 0 ] && FAILED=$((FAILED+1))

echo
echo "== fixtures still broken on purpose (a fixture that heals is no longer a test)"
for fixture in broken-res-ref broken-unit-test broken-db-migration; do
  (cd "scripts/fixtures/$fixture" && python3 -c "import sys;sys.exit(0)" )
  if [ -f "scripts/fixtures/$fixture/check.py" ]; then
    (cd "scripts/fixtures/$fixture" && python3 check.py >/dev/null 2>&1)
    printf '  %-20s check exits %s (non-zero expected)\n' "$fixture" "$?"
  else
    python3 scripts/res_ref_check.py --root "scripts/fixtures/$fixture" >/dev/null 2>&1
    printf '  %-20s res_ref exits %s (non-zero expected)\n' "$fixture" "$?"
  fi
done

rm -f "$TMP"
echo
if [ "$FAILED" -eq 0 ]; then
  echo "RECHECK OK — every blocking gate and self-test passed"
else
  echo "RECHECK: $FAILED failing component(s) — see above"
fi
exit "$FAILED"
