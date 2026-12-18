# The news corpus stays out of this repository

Agent 2 reads news feeds captured ahead of time, because RSS has no date parameter and the six variants must be compared on the same days. Those captures hold publishers' titles and teasers, and this repository is meant to become public, where a file once pushed stays in every clone and fork. So the corpus, its parsed news days and the owner's labels live in a separate private repository that runs its own capture every 3 hours. This repository holds the code and small hand-written fixture days only, and model recordings are made over fixture days, so no publisher text is committed here.

## Considered options

- **An orphan `corpus` branch here.** Rejected: it becomes public with the repository, and a capture commit pushed with `GITHUB_TOKEN` starts no `check` run, so on `main` it would hide a red build from `/issue-to-pr`.
- **Pinned eval days (title, link, teaser) committed here.** Anyone could rerun the eval, but it republishes teasers. Rejected; the owner's call.

## Consequences

- The news desk eval runs only where the private corpus is checked out: locally, by the owner. The nightly CI eval does not run it.
- Capture respects each site's `robots.txt` and identifies itself as `AgentLabNewsdeskBot`. Finextra (`Disallow: /rss/`) and The Defiant's `/api/feed` are left out for that reason.
