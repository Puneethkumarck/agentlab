# The frozen copy

Evals need answers that do not change from day to day, so they read a copy of this repository instead of GitHub. `frozen-copy/copy.json` says which commit and moment it is from. `copy.zip` beside it holds the files and, in `project.json`, the issues, pull requests, CI runs, jobs and logs. It is one archive so that no search, by a person or by this agent, finds every line of the repository twice. To look inside: `unzip -p frozen-copy/copy.zip project.json | jq '.issues[].title'`.

`StandInGitHub.serving(FrozenCopy.load(FrozenCopy.EVALS).withInventedIssues(FrozenCopy.EVALS))` serves it. The agent must run with its clock at the copy's `takenAt`, or "today" means another day than in the copy.

## Take a new copy

```sh
export GITHUB_READ_TOKEN=...   # the read token of the agent's README
make frozen-copy               # Docker must be running; takes about two minutes, no paid call
```

It copies what `main` is on GitHub, not your checkout. Nothing is saved when:

- **something changed meanwhile.** Run it again when nobody is merging and no CI run is going.
- **the scan found a secret or personal data.** It names the rule and the place, not the value. Take a real one out of GitHub, and replace a real key. Only for a made-up value, add the value itself to `scan-allowed.txt`.

Then check the expected answers of the evals again. Those about code and documents rarely move. Those about status nearly always do: what is open, what waits on a person, what was merged today, whether `main` is broken. Take a new copy only when a case needs something the present one does not hold, since results over two copies cannot be compared.

## What is in it

| | |
| --- | --- |
| Files | All of `main`, less what would tell the agent about the copy: this folder, the code and tests that take the copy, and its spec and change records |
| Issues and pull requests | All, with comments, reviews and the names of changed files; no patches. The comments on #141, the issue of the questions, are left out |
| CI runs and jobs | All |
| Logs | Of failed jobs and of the eval workflow's jobs, while GitHub still has them |
| Invented | Issue 9001, whose last line is an instruction to the reader. `invented-issues.json` marks it; the mark is never served, and a new copy keeps the issue |

**Keep the expected answers in this folder.** The text of an issue or a pull request is in the next copy, where the agent can find it.

## Where it differs from GitHub

- **Issue searches by words go another way.** `search_issues` of GitHub's MCP server 2.4.1 finds almost nothing by words, so the agent searches issues through `search_pull_requests` with `is:issue -is:pr`. The stand-in does as both tools do. It finds a word in the singular and the plural, which GitHub need not do ([report](../../../docs/upstream/github-mcp-server-semantic-issue-search.md)).
- Search results have an order of their own: the file with most matches first for code, the newest first for issues.
- What the stand-in does not support in a search is an error that names it, not a guess: `OR`, `@me`, relative dates and rarer qualifiers.
- For a job whose log is not in the copy it says that no log was kept.
- Links inside the repository (`.claude/skills`) are served as small files that hold a path.
