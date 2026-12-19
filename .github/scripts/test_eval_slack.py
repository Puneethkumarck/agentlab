import json
import os
import subprocess
import sys
import unittest
import urllib.error
from pathlib import Path
from unittest import mock

sys.path.insert(0, str(Path(__file__).parent))
import eval_slack

SCRIPT = Path(__file__).with_name("eval_slack.py")
HOOK = "https://hooks.slack.com/services/T0/B0/not-a-real-hook"
RUN = "https://github.com/o/r/actions/runs/7"
HUNK = "--- a/agents/research/evals/results.md\n+++ b/agents/research/evals/results.md\n@@ -7 +7 @@\n"
COMMITTED = "-| claude-opus-5-5 | framework | 15 | 99.0% | 9/9 | 0.9999 | 9.9 s | 2026-12-18 |\n"
FRAMEWORK = "+| claude-opus-5-5 | framework | 15 | 93.3% | 12/14 | 0.0189 | 8.0 s | 2026-12-20 |\n"
HAND_WRITTEN = "+| claude-opus-5-5 | hand-written | 15 | 100.0% | 14/14 | 0.0185 | 5.2 s | 2026-12-20 |\n"
FRAMEWORK_LINE = "• framework (gated): pass rate 93.3%, groundedness 12/14, $0.0189 per task, p95 8.0 s\n"
HAND_WRITTEN_LINE = "• hand-written (reported): pass rate 100.0%, groundedness 14/14, $0.0185 per task, p95 5.2 s\n"


class MessageTest(unittest.TestCase):

    def test_gives_both_loops_and_the_gate(self):
        diff = HUNK + COMMITTED + FRAMEWORK + HAND_WRITTEN
        for outcome, verdict in (("success", "passed"), ("failure", "failed")):
            with self.subTest(outcome=outcome):
                self.assertEqual(
                    eval_slack.message(diff, outcome, RUN),
                    f"Eval on main: The gated loop {verdict}\n{FRAMEWORK_LINE}{HAND_WRITTEN_LINE}{RUN}")

    def test_names_a_loop_that_did_not_finish(self):
        self.assertEqual(
            eval_slack.message(HUNK + COMMITTED + FRAMEWORK, "success", RUN),
            f"Eval on main: The gated loop passed\n{FRAMEWORK_LINE}• hand-written (reported): did not finish\n{RUN}")
        self.assertEqual(
            eval_slack.message(HUNK + HAND_WRITTEN, "failure", RUN),
            "Eval on main: The gated loop gave no result\n• framework (gated): did not finish\n"
            f"{HAND_WRITTEN_LINE}{RUN}")

    def test_shows_no_numbers_when_no_run_finished(self):
        for outcome in ("failure", "skipped", "cancelled", "success", ""):
            with self.subTest(outcome=outcome):
                self.assertEqual(
                    eval_slack.message(HUNK + COMMITTED, outcome, RUN), f"Eval on main: No eval run finished\n{RUN}")

    def test_escapes_slack_markup_in_a_row(self):
        self.assertIn("p95 &lt;!channel&gt; &amp;",
                      eval_slack.message(FRAMEWORK.replace("8.0 s", "<!channel> &"), "success", RUN))


class PostTest(unittest.TestCase):

    def test_sends_the_message_once(self):
        with mock.patch("urllib.request.urlopen") as sent:
            said = eval_slack.post(HOOK, "two\nlines")

        self.assertEqual(said, "Slack: posted to agentlab-evals")
        sent.assert_called_once()
        self.assertEqual(sent.call_args.args[0].full_url, HOOK)
        self.assertEqual(json.loads(sent.call_args.args[0].data), {"text": "two\nlines"})

    def test_reports_a_failure_without_the_webhook(self):
        for error, reason in ((urllib.error.HTTPError(HOOK, 404, HOOK, {}, None), "HTTP 404"),
                              (urllib.error.URLError(HOOK), "URLError"),
                              (ValueError(HOOK), "ValueError")):
            with self.subTest(reason=reason), mock.patch("urllib.request.urlopen", side_effect=error):
                self.assertEqual(eval_slack.post(HOOK, "text"), f"Slack: message not sent, {reason}")

    def test_never_calls_or_names_what_is_not_a_slack_webhook(self):
        for hook, reason in (("", "is empty"), ("https://example.com/private", "is not a Slack webhook URL")):
            with self.subTest(hook=hook), mock.patch("urllib.request.urlopen") as sent:
                self.assertEqual(
                    eval_slack.post(hook, "text"), f"Slack: message not sent, SLACK_EVALS_WEBHOOK {reason}")
                sent.assert_not_called()


class ScriptTest(unittest.TestCase):

    def test_exits_0_when_nothing_is_sent(self):
        env = {name: value for name, value in os.environ.items() if name != "SLACK_EVALS_WEBHOOK"}
        run = subprocess.run([sys.executable, str(SCRIPT)], input="", capture_output=True, text=True, env=env)

        self.assertEqual((run.returncode, run.stdout, run.stderr),
                         (0, "Slack: message not sent, SLACK_EVALS_WEBHOOK is empty\n", ""))


if __name__ == "__main__":
    unittest.main()
