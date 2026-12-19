import io
import json
import os
import stat
import subprocess
import sys
import tempfile
import unittest
import urllib.error
from contextlib import redirect_stdout
from pathlib import Path
from unittest import mock

sys.path.insert(0, str(Path(__file__).parent))
import slack

URL = "https://hooks.slack.com/services/T0/B0/not-a-real-hook"
LINK = "https://github.com/o/r/pull/42/artifacts"
PUBLISH = Path(__file__).with_name("publish.py")


class PostTest(unittest.TestCase):

    def setUp(self):
        tmp = tempfile.TemporaryDirectory()
        self.addCleanup(tmp.cleanup)
        self.hook = Path(tmp.name) / "hook"

    def post(self, title="A change", **urlopen):
        out = io.StringIO()
        with mock.patch.object(slack, "WEBHOOK_FILE", self.hook), \
                mock.patch("urllib.request.urlopen", **urlopen) as sent, redirect_stdout(out):
            posted = slack.post(title, LINK)
        return posted, sent, out.getvalue()

    def test_posts_title_and_link(self):
        self.hook.write_text(URL + "\n")

        posted, sent, _ = self.post("Cost < 1 & rising")

        self.assertTrue(posted)
        request = sent.call_args.args[0]
        self.assertEqual(request.full_url, URL)
        self.assertEqual(json.loads(request.data), {"text": f"Cost &lt; 1 &amp; rising\n{LINK}"})

    def test_without_a_webhook_file_sends_nothing(self):
        posted, sent, out = self.post()

        self.assertFalse(posted)
        sent.assert_not_called()
        self.assertIn("skipped", out)

    def test_a_url_that_is_not_a_slack_webhook_is_never_called_or_printed(self):
        self.hook.write_text("https://example.com/secret")

        posted, sent, out = self.post()

        self.assertFalse(posted)
        sent.assert_not_called()
        self.assertNotIn("secret", out)

    def test_a_slack_failure_is_reported_without_the_webhook(self):
        self.hook.write_text(URL)
        for error in (urllib.error.HTTPError(URL, 404, "no_service", {}, None), urllib.error.URLError("down")):
            with self.subTest(error=error):
                posted, _, out = self.post(side_effect=error)

                self.assertFalse(posted)
                self.assertIn("not posted", out)
                self.assertNotIn(URL, out)


class PublishTest(unittest.TestCase):

    def publish(self, existing):
        with tempfile.TemporaryDirectory() as tmp:
            tmp = Path(tmp)
            pull = {"title": "A change", "head": {"sha": "0123456789"}, "base": {"repo": {"id": 1}}}
            self.script(tmp / "gh", f"""#!{sys.executable}
import sys
a = sys.argv
if a[1:3] == ["auth", "token"]: print("t")
elif "PUT" in a: print('{{"number": 1}}')
elif a[-1].endswith("/artifacts"): print({json.dumps(json.dumps(existing))})
else: print({json.dumps(json.dumps(pull))})
""")
            self.script(tmp / "curl", "#!/bin/sh\ncat >/dev/null\necho '{\"url\": \"https://x/y.png\"}'\n")
            (tmp / "assessment-42.md").write_text("![](./lines-42.png)")
            (tmp / "lines-42.png").write_bytes(b"png")
            (tmp / "pr-42.html").write_text("<p>tour</p>")
            env = {**os.environ, "HOME": str(tmp), "PATH": f"{tmp}{os.pathsep}{os.environ['PATH']}"}
            return subprocess.run([sys.executable, str(PUBLISH), "o/r", "42", str(tmp)],
                                  check=True, capture_output=True, text=True, env=env).stdout

    @staticmethod
    def script(path, text):
        path.write_text(text)
        path.chmod(path.stat().st_mode | stat.S_IEXEC)

    def test_first_publish_goes_to_slack_and_succeeds_without_a_webhook(self):
        self.assertIn("Slack: skipped", self.publish([]))

    def test_publishing_again_is_not_announced(self):
        out = self.publish([{"name": "Assessment"}, {"name": "Code Tour"}])

        self.assertIn("Code Tour: embedded_html", out)
        self.assertNotIn("Slack: skipped", out)
        self.assertIn("already announced", out)


if __name__ == "__main__":
    unittest.main()
