import io
import json
import os
import re
import tempfile
import textwrap
import unittest
import urllib.error
from contextlib import redirect_stdout
from pathlib import Path
from unittest import mock

WORKFLOWS = Path(__file__).parent.parent / "workflows"
WORKFLOW = (WORKFLOWS / "ci-alert.yml").read_text()
SETUP, SCRIPT = WORKFLOW.split("        run: |\n")
HOOK = "https://hooks.slack.com/services/T0/B0/not-a-real-hook"
LINK = "https://github.com/o/r/actions/runs/70"
API = "https://api.example/repos/o/r/actions/"
LISTED = API + "workflows/5/runs?branch=main&event=push&per_page=100"


def run(number, conclusion, attempt=1, message="Add a thing (#7)\n\nbody", author="Ada"):
    return {"id": number * 10, "run_number": number, "run_attempt": attempt, "workflow_id": 5,
            "conclusion": conclusion, "html_url": LINK,
            "head_commit": {"message": message, "author": {"name": author}}}


class ScriptTest(unittest.TestCase):

    def alert(self, event, listed=(), attempts=None, hook=HOOK, slack_error=None):
        """Run the workflow's script; return the texts sent to Slack, its output and its exit."""
        replies = {LISTED: {"workflow_runs": list(listed)}}
        for (number, attempt), conclusion in (attempts or {}).items():
            replies[f"{API}runs/{number * 10}/attempts/{attempt}"] = {"conclusion": conclusion}
        sent = []

        def urlopen(request, timeout):
            if request.full_url == hook:
                if slack_error:
                    raise slack_error
                self.assertIsNone(request.get_header("Authorization"))
                sent.append(json.loads(request.data)["text"])
                return io.BytesIO(b"ok")
            self.assertEqual(request.get_header("Authorization"), "Bearer t")
            return io.BytesIO(json.dumps(replies[request.full_url]).encode())

        with tempfile.TemporaryDirectory() as tmp:
            path = Path(tmp) / "event.json"
            path.write_text(json.dumps({"workflow_run": event}))
            env = {"GITHUB_EVENT_PATH": str(path), "GITHUB_API_URL": "https://api.example",
                   "GITHUB_REPOSITORY": "o/r", "GITHUB_TOKEN": "t", "SLACK_CI_WEBHOOK": hook}
            out, failure = io.StringIO(), None
            with mock.patch.dict(os.environ, env), mock.patch("urllib.request.urlopen", urlopen), \
                    redirect_stdout(out):
                try:
                    exec(compile(textwrap.dedent(SCRIPT), "ci-alert.yml", "exec"), {})
                except SystemExit as stop:
                    failure = stop.code
        return sent, out.getvalue(), failure

    def test_a_red_run_is_posted(self):
        for conclusion in ("failure", "timed_out"):
            with self.subTest(conclusion=conclusion):
                self.assertEqual(
                    self.alert(run(7, conclusion)),
                    ([f"main is red: Add a thing (#7) (Ada)\n{LINK}"], "Slack: posted to agentlab-ci\n", None))

    def test_the_first_green_run_after_a_red_one_is_posted(self):
        green = ([f"main is green again: Add a thing (#7) (Ada)\n{LINK}"], "Slack: posted to agentlab-ci\n", None)
        for name, event, listed, attempts in (
                ("red before", run(7, "success"), [run(7, "success"), run(6, "timed_out"), run(5, "success")], {}),
                ("cancelled between", run(7, "success"), [run(6, "cancelled"), run(5, "failure")], {}),
                ("rerun of a red run", run(7, "success", 2), [run(6, "success")], {(7, 1): "failure"}),
                ("cancelled attempt between", run(7, "success", 3), [run(6, "success")],
                 {(7, 2): "cancelled", (7, 1): "failure"}),
                ("only attempts without a verdict", run(7, "success", 2), [run(6, "failure")], {(7, 1): "cancelled"}),
                ("red run being rerun", run(7, "success"), [run(6, None, 2), run(5, "success")], {(6, 1): "failure"}),
                ("rerun of a red run cancelled", run(7, "success"), [run(6, "cancelled", 2), run(5, "success")],
                 {(6, 1): "failure"})):
            with self.subTest(name):
                self.assertEqual(self.alert(event, listed, attempts), green)

    def test_other_runs_post_nothing(self):
        for name, event, listed, attempts in (
                ("green before", run(7, "success"), [run(7, "success"), run(6, "success"), run(5, "failure")], {}),
                ("first run", run(1, "success"), [run(1, "success")], {}),
                ("green attempt before", run(7, "success", 2), [run(6, "failure")], {(7, 1): "success"}),
                ("newer verdict", run(7, "success", 2), [run(8, "success"), run(6, "failure")], {(7, 1): "failure"}),
                ("newer red run being rerun", run(7, "success", 2), [run(8, None, 2)],
                 {(8, 1): "failure", (7, 1): "failure"}),
                ("cancelled", run(7, "cancelled"), [run(6, "failure")], {})):
            with self.subTest(name):
                self.assertEqual(self.alert(event, listed, attempts), ([], "Nothing to post\n", None))

    def test_a_red_rerun_says_whether_main_has_a_newer_verdict(self):
        for listed, state in (([run(8, "success")], "an older run on main failed"), ([run(8, None)], "main is red")):
            with self.subTest(state=state):
                sent, _, _ = self.alert(run(7, "failure", 2), listed)

                self.assertEqual(sent, [f"{state}: Add a thing (#7) (Ada)\n{LINK}"])

    def test_a_title_and_an_author_are_data(self):
        title = """$(id) `id` '; "{0}" <!channel> & ${{ x }}"""

        sent, _, _ = self.alert(run(7, "failure", message=title, author="<@U1>"))

        self.assertEqual(
            sent, [f"""main is red: $(id) `id` '; "{{0}}" &lt;!channel&gt; &amp; ${{{{ x }}}} (&lt;@U1&gt;)\n{LINK}"""])

    def test_an_alert_that_is_not_sent_fails_without_the_webhook(self):
        for error, reason in ((urllib.error.HTTPError(HOOK, 404, HOOK, {}, None), "HTTP 404"),
                              (urllib.error.URLError(HOOK), "URLError"), (ValueError(HOOK), "ValueError")):
            with self.subTest(reason=reason):
                self.assertEqual(
                    self.alert(run(7, "failure"), slack_error=error), ([], "", f"Alert failed: {reason}"))
        for hook in ("", " \n", "https://example.com/private"):
            with self.subTest(hook=hook):
                self.assertEqual(
                    self.alert(run(7, "failure"), hook=hook),
                    ([], "", "Slack: not posted, SLACK_CI_WEBHOOK is empty or not a Slack webhook URL"))


class WorkflowTest(unittest.TestCase):

    def test_runs_for_pushes_to_main_with_read_access_to_actions_only(self):
        settings = "\n".join(line for line in SETUP.splitlines() if not line.lstrip().startswith("#"))

        self.assertEqual(settings, """name: ci-alert

on:
  workflow_run:
    workflows: [check]
    types: [completed]
    branches: [main]

permissions:
  actions: read

jobs:
  alert:
    name: Slack alert
    if: github.repository == 'Puneethkumarck/agentlab' && github.event.workflow_run.event == 'push' && github.event.workflow_run.head_branch == 'main'
    runs-on: ubuntu-latest
    timeout-minutes: 5
    steps:
      - name: Post to Slack
        shell: python
        env:
          GITHUB_TOKEN: ${{ github.token }}
          SLACK_CI_WEBHOOK: ${{ secrets.SLACK_CI_WEBHOOK }}""")

    def test_the_script_is_the_last_thing_and_holds_no_expression(self):
        self.assertNotIn("${{", SCRIPT)
        self.assertTrue(all(line.startswith(" " * 10) for line in SCRIPT.splitlines() if line))

    def test_the_check_workflow_reads_no_secret(self):
        check = (WORKFLOWS / "check.yml").read_text()

        self.assertIsNone(re.search(r"\bsecrets\s*[.\[:]", check))
        self.assertIn("\nname: check\n", check)


if __name__ == "__main__":
    unittest.main()
