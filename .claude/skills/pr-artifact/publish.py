#!/usr/bin/env python3
"""Attach a pull request's Assessment (Markdown + PNG) and Code Tour (HTML) as PR artifacts.

usage: publish.py <owner/repo> <pr-number> <dir>   (needs an authenticated gh)

<dir> holds assessment-<n>.md, lines-<n>.png and pr-<n>.html from assessment.py and render.py.
Each artifact is tied to the PR's head commit. Publishing again under the same name saves
a new version of that artifact, which GitHub keeps in its history. The first publish on a PR is
announced in Slack (slack.py).
"""
import json, os, subprocess, sys, urllib.parse

import slack

repo, n, d = sys.argv[1], sys.argv[2], sys.argv[3]

def gh(*a, input=None):
    return subprocess.run(["gh", *a], check=True, capture_output=True, text=True, input=input).stdout

pull = json.loads(gh("api", f"repos/{repo}/pulls/{n}"))
head, repo_id = pull["head"]["sha"], pull["base"]["repo"]["id"]
announced = any(a["name"] == "Code Tour" for a in json.loads(gh("api", f"repos/{repo}/pulls/{n}/artifacts")))

def upload(path, ctype):
    """Send the bytes to GitHub's upload host. In Actions, reserve an upload grant on the PR first
    (as gh-pr-artifact does): that is how an Actions token may upload; a user token needs none."""
    name, size = os.path.basename(path), os.path.getsize(path)
    q = {"name": name, "content_type": ctype, "repository_id": repo_id}
    if os.environ.get("GITHUB_ACTIONS") == "true":
        grant = json.loads(gh("api", "--method", "POST", f"repositories/{repo_id}/pulls/{n}/artifacts/attachment-uploads",
                              "-f", f"name={name}", "-F", f"size={size}", "-f", f"content_type={ctype}"))
        q["upload_token"] = grant["upload_token"]
    q = urllib.parse.urlencode(q)
    token = gh("auth", "token").strip()
    out = subprocess.run(["curl", "-sS", "--fail-with-body", "-X", "POST", "-H", "@-",
                          "-H", "Content-Type: application/octet-stream", "-H", "Accept: application/vnd.github+json",
                          "--data-binary", f"@{path}", f"https://uploads.github.com/user-attachments/assets?{q}"],
                         input=f"Authorization: Bearer {token}\n", capture_output=True, text=True, check=True).stdout
    return json.loads(out)["url"]

def put(name, typ, body_path):
    r = json.loads(gh("api", "--method", "PUT", f"repos/{repo}/pulls/{n}/artifacts/{urllib.parse.quote(name)}",
                      "-f", f"type={typ}", "-f", f"commit_oid={head}", "-F", f"body=@{body_path}"))
    print(f"{name}: {typ}, artifact #{r.get('number')}, commit {head[:7]}")

md_path, png = f"{d}/assessment-{n}.md", f"{d}/lines-{n}.png"
md = open(md_path).read()
url = upload(png, "image/png")
print(f"uploaded {os.path.basename(png)} -> {url}")
md = md.replace(f"./lines-{n}.png", url)
final = f"{d}/assessment-{n}.published.md"
open(final, "w").write(md)
put("Assessment", "generic", final)
put("Code Tour", "embedded_html", f"{d}/pr-{n}.html")
if announced:
    print("Slack: already announced, so not posted again")
else:
    slack.post(f"PR {n}: {pull['title']} (Assessment and Code Tour)", f"https://github.com/{repo}/pull/{n}/artifacts")
