"""What assessment.py and render.py read of a pull request, through gh."""
import json, subprocess

def gh(*a):
    # A diff holds its files' own bytes, whatever their encoding.
    return subprocess.run(["gh", *a], check=True, capture_output=True, encoding="utf-8", errors="replace").stdout

def files(n):
    """Every changed file; gh pr view --json files stops at 100."""
    pages = json.loads(gh("api", "--paginate", "--slurp", f"repos/{{owner}}/{{repo}}/pulls/{n}/files?per_page=100"))
    return [{"path": f["filename"], "additions": f["additions"], "deletions": f["deletions"]} for page in pages for f in page]
