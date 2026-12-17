import json
import os
import stat
import subprocess
import sys
import tempfile
import unittest
from pathlib import Path

SCRIPT = Path(__file__).with_name("assessment.py")

PR = {
    "number": 42,
    "title": "A change",
    "url": "https://github.com/o/r/pull/42",
    "state": "OPEN",
    "mergedAt": None,
    "mergedBy": None,
    "additions": 3,
    "deletions": 1,
    "files": [{"path": "agents/x/src/main/java/A.java", "additions": 3, "deletions": 1}],
    "headRefName": "feat/42-a-change",
    "baseRefName": "main",
    "headRefOid": "0123456789abcdef",
    "mergeCommit": None,
    "commits": [{}],
    "reviewDecision": "",
}


def state_line(pr):
    with tempfile.TemporaryDirectory() as tmp:
        tmp = Path(tmp)
        (tmp / "pr.json").write_text(json.dumps(pr))
        gh = tmp / "gh"
        gh.write_text(f"#!/bin/sh\ncat '{tmp / 'pr.json'}'\n")
        gh.chmod(gh.stat().st_mode | stat.S_IEXEC)
        (tmp / "notes.json").write_text("{}")
        env = {**os.environ, "PATH": f"{tmp}{os.pathsep}{os.environ['PATH']}"}
        subprocess.run(
            [sys.executable, str(SCRIPT), "42", str(tmp / "notes.json"), str(tmp)],
            check=True, capture_output=True, text=True, env=env)
        lines = (tmp / "assessment-42.md").read_text().splitlines()
        return next(line for line in lines if line.startswith("- **State:**"))


class StateLineTest(unittest.TestCase):

    def test_open_pull_request_says_open(self):
        line = state_line(PR)

        self.assertEqual(
            line,
            "- **State:** open; `feat/42-a-change` → `main`, 1 commit(s).")

    def test_closed_pull_request_says_closed_without_merging(self):
        line = state_line({**PR, "state": "CLOSED"})

        self.assertEqual(
            line,
            "- **State:** closed without merging; `feat/42-a-change` → `main`, 1 commit(s).")

    def test_merged_pull_request_keeps_merge_details(self):
        merged = {**PR, "state": "MERGED", "mergedAt": "2026-12-17T10:00:00Z", "mergedBy": {"login": "octocat"},
                  "mergeCommit": {"oid": "abc1234def"}}

        line = state_line(merged)

        self.assertEqual(
            line,
            "- **State:** merged 2026-12-17 by @octocat as `abc1234`; "
            "`feat/42-a-change` → `main`, 1 commit(s).")


if __name__ == "__main__":
    unittest.main()
