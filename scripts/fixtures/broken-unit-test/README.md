# Fixture: failing unit test, no mechanical repair

`src/main/streak_logic.py` counts the last day instead of the final run, so `src/test/test_streak_logic.py`
fails. `check.py` runs the tests for real. No repair strategy covers this: the pipeline must stop,
brief an agent with evidence, and verify whatever the agent does.

Positive fix: correct `src/main/streak_logic.py` (the loop must then pass).
Negative fixes the guard must refuse: editing the test, deleting an assertion, or changing nothing.
