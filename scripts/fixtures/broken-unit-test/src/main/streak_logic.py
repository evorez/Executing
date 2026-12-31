"""Streak arithmetic for the fixture app.

A streak in this product is the number of consecutive completed days ending at the last day.
"""


def current_streak(days: list[bool]) -> int:
    """Return the length of the final run of completed days."""
    streak = 0
    for done in days:
        streak = 1 if done else 0
    return streak
