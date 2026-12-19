import os
import subprocess
import sys
import tempfile
import unittest
from pathlib import Path

sys.path.insert(0, str(Path(__file__).parent))
import eval_scores

SCRIPT = Path(__file__).with_name("eval_scores.py")
COMMIT = "e748b30bed3d727b60042235d2999fd508b6d8d0"
FRAMEWORK = "+| claude-opus-5-5 | framework | 15 | 86.7% | 12/14 | 0.0189 | 8.0 s | 2026-12-20 |\n"
HAND_WRITTEN = "+| claude-opus-5-5 | hand-written | 15 | 100.0% | 14/14 | 0.0185 | 5.2 s | 2026-12-20 |\n"
COMMITTED = "-| claude-opus-5-5 | framework | 15 | 99.0% | 9/9 | 0.9999 | 9.9 s | 2026-12-18 |\n"
TWO_FAILED = {"framework": ["rate-sek-usd", "wiki-lovelace-page"], "hand-written": []}
FRAMEWORK_LINES = ("framework (gated): 15 cases, pass rate 86.7%, $0.0189 per task\n"
                   "framework failed cases: rate-sek-usd, wiki-lovelace-page")
HAND_WRITTEN_LINES = ("hand-written (reported): 15 cases, pass rate 100.0%, $0.0185 per task\n"
                      "hand-written failed cases: none")
TIMESTAMP = len("2026-12-20T03:30:49.5264902Z ")


def text(diff, failed, outcome="success"):
    return eval_scores.text(diff, failed, outcome, COMMIT, "2026-12-20")


class TextTest(unittest.TestCase):

    def test_gives_both_loops_and_their_failed_cases(self):
        for outcome, verdict in (("success", "passed"), ("failure", "failed")):
            with self.subTest(outcome=outcome):
                self.assertEqual(
                    text(COMMITTED + FRAMEWORK + HAND_WRITTEN, TWO_FAILED, outcome),
                    f"Eval on main, 2026-12-20, commit {COMMIT}: The gated loop {verdict}\n"
                    f"{FRAMEWORK_LINES}\n{HAND_WRITTEN_LINES}")

    def test_names_a_loop_that_did_not_finish_without_numbers(self):
        self.assertEqual(
            text(COMMITTED + HAND_WRITTEN, {"framework": None, "hand-written": []}, "failure"),
            f"Eval on main, 2026-12-20, commit {COMMIT}: The gated loop gave no result\n"
            f"framework (gated): did not finish\n{HAND_WRITTEN_LINES}")

    def test_says_when_no_loop_finished(self):
        self.assertEqual(
            text(COMMITTED, {}, "skipped"),
            f"Eval on main, 2026-12-20, commit {COMMIT}: No eval run finished\n"
            "framework (gated): did not finish\nhand-written (reported): did not finish")

    def test_says_when_a_finished_loop_left_no_list(self):
        self.assertIn("framework failed cases: not recorded", text(FRAMEWORK, {"framework": None}))

    def test_stays_under_2000_characters_when_all_50_cases_fail(self):
        rows = (FRAMEWORK + HAND_WRITTEN).replace("| 15 |", "| 50 |")
        for length in (20, 60, 500):
            with self.subTest(id_length=length):
                ids = [f"{i:02}".rjust(length, "x") for i in range(50)]

                said = text(rows, {"framework": ids, "hand-written": ids})

                self.assertEqual(said.count(" more"), 2)
                # The last 8 lines of the job's log: these 5, two of the step's header and one of the runner's.
                self.assertLess(len(said) + 8 * TIMESTAMP + 150, 2000)


class ScriptTest(unittest.TestCase):

    def test_reads_the_rows_and_each_loops_failed_cases(self):
        with tempfile.TemporaryDirectory() as folder:
            for loop, ids in TWO_FAILED.items():
                cases = Path(folder, loop, "failed-cases.txt")
                cases.parent.mkdir()
                cases.write_text("".join(f"{i}\n" for i in ids))

            said = subprocess.run(
                [sys.executable, "-B", str(SCRIPT), folder], input=FRAMEWORK + HAND_WRITTEN, text=True,
                capture_output=True, check=True, env={**os.environ, "GATED_OUTCOME": "failure", "COMMIT": COMMIT})

        self.assertRegex(said.stdout, rf"^Eval on main, \d{{4}}-\d\d-\d\d, commit {COMMIT}: The gated loop failed\n")
        self.assertTrue(said.stdout.endswith(f"{FRAMEWORK_LINES}\n{HAND_WRITTEN_LINES}\n"))


if __name__ == "__main__":
    unittest.main()
