import pathlib
import sys
import unittest

sys.path.insert(0, str(pathlib.Path(__file__).resolve().parents[1] / "main"))

from streak_logic import current_streak  # noqa: E402


class StreakLogicTest(unittest.TestCase):
    def test_three_completed_days_in_a_row(self):
        self.assertEqual(3, current_streak([True, True, True]))

    def test_streak_counts_only_the_final_run(self):
        self.assertEqual(2, current_streak([True, True, False, True, True]))


if __name__ == "__main__":
    unittest.main()
