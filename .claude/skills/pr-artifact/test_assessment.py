import sys
import tempfile
import unittest
from pathlib import Path

sys.path.insert(0, str(Path(__file__).parent))
import fake_gh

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


def assessment_lines(pr):
    with tempfile.TemporaryDirectory() as tmp:
        tmp = Path(tmp)
        fake_gh.run("assessment.py", pr, {}, tmp, tmp)
        return (tmp / "assessment-42.md").read_text().splitlines()


def state_line(pr):
    return next(line for line in assessment_lines(pr) if line.startswith("- **State:**"))


def size_line(pr):
    return next(line for line in assessment_lines(pr) if line.startswith("- **Size:**"))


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


class AreaTest(unittest.TestCase):

    def test_every_gradle_test_source_set_counts_as_tests(self):
        files = [{"path": f"agents/x/src/{source_set}/java/T.java", "additions": 1, "deletions": 0}
                 for source_set in ("test", "integrationTest", "businessTest", "testFixtures", "eval")]
        files.append({"path": "agents/x/src/main/java/A.java", "additions": 2, "deletions": 0})

        line = size_line({**PR, "additions": 7, "deletions": 0, "files": files})

        self.assertEqual(
            line,
            "- **Size:** +7 −0 in 6 files. 0 of those lines are recorded or generated files; "
            "2 are production code and 5 are tests.")

    def test_files_past_the_first_hundred_are_counted(self):
        files = [{"path": f"agents/x/src/test/java/T{i}.java", "additions": 2, "deletions": 1} for i in range(115)]
        files.append({"path": "agents/x/src/main/java/A.java", "additions": 4, "deletions": 0})

        line = size_line({**PR, "additions": 234, "deletions": 115, "files": files})

        self.assertEqual(
            line,
            "- **Size:** +234 −115 in 116 files. 0 of those lines are recorded or generated files; "
            "4 are production code and 345 are tests.")


if __name__ == "__main__":
    unittest.main()
