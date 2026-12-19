"""A stand-in for gh in the tests: it answers from files and reaches no network."""
import json, os, stat, subprocess, sys
from pathlib import Path


def run(script, pr, notes, out, tmp, diff=b""):
    """Run a script of this folder on pull request 42 with a fake gh first on the PATH."""
    files = [{"filename": f["path"], "additions": f["additions"], "deletions": f["deletions"]} for f in pr["files"]]
    pages = [files[i:i + 100] for i in range(0, len(files), 100)]
    (tmp / "view.json").write_text(json.dumps({**pr, "files": pr["files"][:100]}))
    (tmp / "pages.json").write_text(json.dumps(pages))
    (tmp / "diff").write_bytes(diff)
    (tmp / "notes.json").write_text(json.dumps(notes))
    gh = tmp / "gh"
    gh.write_text(f"""#!/bin/sh
case "$*" in
  "pr view 42 "*) cat '{tmp}/view.json' ;;
  "pr diff 42") cat '{tmp}/diff' ;;
  "api --paginate --slurp repos/{{owner}}/{{repo}}/pulls/42/files?per_page=100") cat '{tmp}/pages.json' ;;
  *) echo "unexpected: $*" >&2; exit 1 ;;
esac
""")
    gh.chmod(gh.stat().st_mode | stat.S_IEXEC)
    env = {**os.environ, "PATH": f"{tmp}{os.pathsep}{os.environ['PATH']}"}
    subprocess.run([sys.executable, "-B", str(Path(__file__).with_name(script)), "42", str(tmp / "notes.json"), str(out)],
                   check=True, capture_output=True, text=True, env=env)
