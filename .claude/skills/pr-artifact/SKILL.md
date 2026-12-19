---
name: pr-artifact
description: Attach GitHub pull request artifacts to one PR of this repo - an Assessment (Markdown brief with an attached chart of where the lines went) and a Code Tour (HTML page of the code diff with notes inline), both tied to the PR head commit. Use when the user says "PR artifact", "code tour", "walk me through PR #N", "annotate PR #N" or runs `/pr-artifact <number>`.
---

Attach two artifacts to pull request `<number>` (open or merged). They appear in its **Artifacts** tab ([GitHub pull request artifacts](https://docs.github.com/en/pull-requests/reference/pull-request-artifacts), public preview). To see the tab, a viewer turns on **profile picture → Feature preview → Pull Request Artifacts**. Needs an authenticated `gh` and Python 3 with Pillow.

1. Read the change: `gh pr view <number> --json title,body` and `gh pr diff <number>` (`--json files` would stop at 100 files). Skip the diff of recorded or generated files (test recordings such as WireMock JSON, generated API specs, lockfiles). For a big PR, have an agent read the code diff and write the notes.
2. Write the notes file to the session scratchpad as `<number>.json`:
   - `lede`: two or three sentences on what the change does and why.
   - `points`: four to six bullets, one fact each, taken from the diff and not from the description alone.
   - `picture` (optional): a small HTML fragment, either `<table class="lv stack">` or `<ul class="steps">` with `<li class="k">` for the key step.
   - `notes`: `{ "<path>": [{ "match": "<text from one diff line of that file>", "text": "<note>" }] }`. A note says why the line is there or what it guards against, not what it says. State only what the diff shows, and mark a guess as one.
   - `fold` (optional): a regex of paths to list without their diff. It replaces the default, which covers `src/test/resources/**/*.json`, `openapi/` and lockfiles.
3. Render, from the repo root (`<dir>` is the scratchpad):
   - `python3 .claude/skills/pr-artifact/render.py <number> <dir>/<number>.json <dir>/pr-<number>.html` writes the Code Tour and prints the note count. A `match` that is not in its file's diff falls to the end of that file: fix it and render again.
   - `python3 .claude/skills/pr-artifact/assessment.py <number> <dir>/<number>.json <dir>` writes `assessment-<number>.md` and the chart `lines-<number>.png`. Look at the chart once.
4. Publish: `python3 .claude/skills/pr-artifact/publish.py <owner>/<repo> <number> <dir>`. It uploads the chart as a Markdown attachment, then `PUT`s `Assessment` (type `generic`) and `Code Tour` (type `embedded_html`) to `/repos/{owner}/{repo}/pulls/{n}/artifacts/{name}`, with the head commit as `commit_oid`. Publishing again under the same name saves a new version. The first publish on a PR is also posted to the Slack channel `agentlab-artifacts` through the webhook in `~/.config/agentlab/slack-artifacts-webhook`; without that file it says `Slack: skipped`, and a Slack failure never fails the publish.
5. Check the PR's Artifacts tab, then give the user the link `https://github.com/<owner>/<repo>/pull/<number>/artifacts`. Everyone who can see the PR can see the artifacts, so check that the diff shows no secret or internal ID; if it does, say so before publishing.

Done when both artifacts are on the PR's head commit and the user has the Artifacts tab link.

## Versions

Every save is a new version; nothing is overwritten.

- `GET repos/{o}/{r}/pulls/{n}/artifacts/{number}` returns `.artifact` and `.versions[]` (each with `version`, `body`, `commit_oid`).
- `PATCH` the same path with `body` saves a new version. Send `commit_oid` in the same request, because a PATCH without it saves a version with no commit.
- To restore version K, PATCH that version's `body` and `commit_oid`. The restore is saved as a new version, as `gh pr-artifact edit --restore-version K` does.
- `DELETE` removes an artifact for good; its versions cannot be restored.
