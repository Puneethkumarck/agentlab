#!/usr/bin/env python3
"""Print this job's eval scores in a few short lines, for the log of the `eval scores` job.

usage: git diff -U0 --no-color -- agents/research/evals/results.md | eval_scores.py <transcripts folder>

Reads the same rows as eval_slack.py, and each loop's failed cases from <folder>/<loop>/failed-cases.txt,
which the eval task writes when a loop finishes. GATED_OUTCOME and COMMIT come from the environment.
"""
import datetime, os, sys
from pathlib import Path

from eval_slack import GATED, LOOPS, results, verdict

# Of one loop's ids: both loops then fit in the 2,000 characters a reader takes (#139).
MOST_CHARACTERS = 380


def failed_cases(folder, loop):
    """Return the ids of the cases that failed, or None when the loop left no list."""
    file = Path(folder, loop, "failed-cases.txt")
    return file.read_text().splitlines() if file.is_file() else None


def named(ids):
    if ids is None:
        return "not recorded"
    shown = list(ids)
    while len(", ".join(shown)) > MOST_CHARACTERS:
        shown.pop()
    more = [f"and {len(ids) - len(shown)} more"] if len(shown) < len(ids) else []
    return ", ".join([*shown, *more]) or "none"


def lines(loop, rows, failed):
    name = f"{loop} ({'gated' if loop == GATED else 'reported'})"
    if loop not in rows:
        return [f"{name}: did not finish"]
    row = rows[loop]
    return [f"{name}: {row['Cases']} cases, pass rate {row['Pass rate']}, ${row['Cost per task (USD)']} per task",
            f"{loop} failed cases: {named(failed.get(loop))}"]


def text(diff, failed, outcome, commit, day):
    rows = results(diff)
    head = f"Eval on main, {day}, commit {commit}: {verdict(rows, outcome)}"
    return "\n".join([head, *(line for loop in LOOPS for line in lines(loop, rows, failed))])


if __name__ == "__main__":
    print(text(sys.stdin.read(), {loop: failed_cases(sys.argv[1], loop) for loop in LOOPS},
               os.environ.get("GATED_OUTCOME", ""), os.environ.get("COMMIT", ""),
               datetime.datetime.now(datetime.timezone.utc).date().isoformat()))
