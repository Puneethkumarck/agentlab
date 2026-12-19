import sys
import tempfile
import unittest
from pathlib import Path

sys.path.insert(0, str(Path(__file__).parent))
import fake_gh

PR = {"number": 42, "title": "A change", "url": "https://github.com/o/r/pull/42", "mergedAt": None,
      "additions": 1, "deletions": 0, "headRefName": "feat/42-a-change", "baseRefName": "main"}


def code_tour(files, diff):
    with tempfile.TemporaryDirectory() as tmp:
        tmp = Path(tmp)
        fake_gh.run("render.py", {**PR, "files": files}, {}, tmp / "pr.html", tmp, diff)
        return (tmp / "pr.html").read_text()


class RenderTest(unittest.TestCase):

    def test_bytes_that_are_not_utf_8_are_replaced(self):
        page = code_tour(
            [{"path": "feed.xml", "additions": 1, "deletions": 0}],
            b"diff --git a/feed.xml b/feed.xml\n@@ -0,0 +1 @@\n+a bank\x92s caf\xc3\xa9\n")

        self.assertIn("<td>+a bank\ufffds café</td>", page)

    def test_files_past_the_first_hundred_are_listed(self):
        page = code_tour([{"path": f"f{i}.txt", "additions": i, "deletions": 0} for i in range(116)], b"")

        self.assertIn("<h2>116 files</h2>", page)
        self.assertIn('<code>f115.txt</code></a>', page)
        self.assertIn('<span class="pl">+115</span>', page)


if __name__ == "__main__":
    unittest.main()
