#!/usr/bin/env python3
"""Write a pull request's Assessment: a Markdown brief plus a PNG of where its lines went.

usage: assessment.py <pr-number> <notes.json> <out-dir>   (run inside the repo; needs gh, Pillow)

Writes <out-dir>/assessment-<n>.md and <out-dir>/lines-<n>.png. The Markdown references
the PNG by its local path; the publish step uploads it and swaps in the GitHub URL.
"""
import json, re, subprocess, sys
from PIL import Image, ImageDraw, ImageFont

n, notes_path, out = sys.argv[1], sys.argv[2], sys.argv[3]
gh = lambda *a: subprocess.run(["gh", *a], check=True, capture_output=True, text=True).stdout
pr = json.loads(gh("pr", "view", n, "--json",
                   "number,title,url,state,mergedAt,mergedBy,additions,deletions,files,headRefName,baseRefName,headRefOid,mergeCommit,commits,reviewDecision"))
notes = json.load(open(notes_path))
FOLD = re.compile(notes.get("fold", r"src/test/resources/.*\.json$|/openapi/|\.lock$|lockfile"))
TEST_SOURCES = re.compile(r"(^|/)src/(test|integrationTest|businessTest|testFixtures|eval)/")

def area(p):
    if FOLD.search(p): return "Recorded or generated"
    if TEST_SOURCES.search(p): return "Tests"
    if "/src/main/" in p: return "Production code"
    if p.startswith("website/"): return "Website"
    return "Docs and config"

ORDER = ["Production code", "Tests", "Website", "Docs and config", "Recorded or generated"]
COLOR = {"Production code": "#ff5c8a", "Tests": "#8fd3ff", "Website": "#ffd166",
         "Docs and config": "#c9d8e6", "Recorded or generated": "#4b6a88"}
tot = {k: [0, 0] for k in ORDER}  # lines, files
for f in pr["files"]:
    a = area(f["path"]); tot[a][0] += f["additions"] + f["deletions"]; tot[a][1] += 1
rows = [(k, *tot[k]) for k in ORDER if tot[k][1]]

# --- chart -------------------------------------------------------------------
def font(size, bold=False):
    for p in (["/System/Library/Fonts/Supplemental/Arial Bold.ttf"] if bold else []) + [
            "/System/Library/Fonts/Supplemental/Arial.ttf", "/Library/Fonts/Arial.ttf",
            "/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf"]:
        try: return ImageFont.truetype(p, size)
        except OSError: pass
    return ImageFont.load_default()

W, pad, rowh = 1200, 48, 64
H = pad * 2 + 70 + rowh * len(rows)
img = Image.new("RGB", (W, H), "#0a2540"); d = ImageDraw.Draw(img)
d.text((pad, pad), f"PR #{pr['number']}: where the {sum(r[1] for r in rows):,} changed lines went",
       font=font(30, True), fill="#ffffff")
biggest = max(r[1] for r in rows) or 1
label_w, num_w = 300, 210
bar_w = W - pad * 2 - label_w - num_w
for i, (k, lines, files) in enumerate(rows):
    y = pad + 70 + i * rowh
    d.text((pad, y + 8), k, font=font(22), fill="#c9d8e6")
    w = max(4, int(bar_w * lines / biggest))
    d.rectangle([pad + label_w, y + 6, pad + label_w + w, y + 38], fill=COLOR[k])
    d.text((pad + label_w + bar_w + 16, y + 8), f"{lines:,} lines · {files} files", font=font(20), fill="#ffffff")
png = f"{out}/lines-{n}.png"
img.save(png, optimize=True)

# --- markdown ----------------------------------------------------------------
noted = {p: len(v) for p, v in notes.get("notes", {}).items()}
focus = sorted((f for f in pr["files"] if area(f["path"]) == "Production code"),
               key=lambda f: -(f["additions"] + f["deletions"]))[:6]
merged_by = (pr.get("mergedBy") or {}).get("login", "")
mc = (pr.get("mergeCommit") or {}).get("oid", "")[:7]
md = [f"## Assessment of #{pr['number']}", "",
      f"**{pr['title']}**", "",
      "- **State:** " + (f"merged {pr['mergedAt'][:10]}" + (f" by @{merged_by}" if merged_by else "") +
                         (f" as `{mc}`" if mc else "") if pr.get("mergedAt")
                         else "closed without merging" if pr.get("state") == "CLOSED" else "open") +
      f"; `{pr['headRefName']}` → `{pr['baseRefName']}`, {len(pr['commits'])} commit(s).",
      f"- **Size:** +{pr['additions']:,} −{pr['deletions']:,} in {len(pr['files'])} files. "
      f"{tot['Recorded or generated'][0]:,} of those lines are recorded or generated files; "
      f"{tot['Production code'][0]:,} are production code and {tot['Tests'][0]:,} are tests.",
      "", f"![Changed lines by area for PR #{pr['number']}](./lines-{n}.png)", "",
      "### What changed", "", notes.get("lede", ""), ""]
md += [f"- {p}" for p in notes.get("points", [])]
md += ["", "### Where to look", "",
       "The production files with the most changed lines, and how many Code Tour notes each has:", "",
       "| File | Lines | Notes |", "|---|---:|---:|"]
md += [f"| `{f['path'].split('/src/main/java/')[-1]}` | +{f['additions']} −{f['deletions']} | {noted.get(f['path'], 0)} |" for f in focus]
md += ["", "### Not reviewed here", "",
       f"{tot['Recorded or generated'][1]} recorded or generated files ({tot['Recorded or generated'][0]:,} lines), "
       "such as recorded test fixtures, lockfiles and generated API specs, are counted above but not read. "
       "The build checks them; this brief does not.", "",
       "The **Code Tour** artifact on this pull request has the source diff with notes inline.", "",
       "<sub>Written by Claude from `gh pr view` and `gh pr diff`. It is a reading of the change, not a CI or approval verdict.</sub>"]
open(f"{out}/assessment-{n}.md", "w").write("\n".join(md) + "\n")
print(f"wrote {out}/assessment-{n}.md and {png}")
