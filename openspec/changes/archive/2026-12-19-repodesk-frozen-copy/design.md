## Context

`StandInGitHub` serves a made-up shop from `tiny-repository` and `tiny-project`. Its searches know a handful of terms and parts of it are constants. The evals need the same stand-in over the real repository.

Measured on 2026-12-19: 1,549 files (3.5 MB), 172 issues and pull requests, 88 comments, 491 CI runs. 123 runs failed, most of them in seconds and without a log, because GitHub billing is blocked.

## Decisions

**The moment is when the command runs.** GitHub cannot show an earlier state. The draft answers of #141 were checked at `88d64a49`, so the cases about status have moved; they are listed on #141, and #147 compares them again.

**Read through the pinned MCP server, not the REST API.** The copy then holds that server's own output, fields REST does not have included (an issue's project status). `make frozen-copy` starts the image that `compose.yaml` pins, and stops it. Files come from `git archive` of `main`'s commit: the server would need a call per file.

**All from the same moment.** The command fetches `main`, the list of issues and pull requests with their update times, and the newest runs, before and after reading. When they differ, it saves nothing and says what changed. Reading takes a minute or two, so running it again is cheap.

**One archive, not loose files.** `evals/frozen-copy/copy.zip` beside a readable `copy.json` (repository, commit, time, counts). Loose files would put a second, old hit behind every search in this repository, by people, by coding agents and by the live agent itself, which reads `main`. The format checks would also walk them. The price: a pull request does not show what changed inside, so the counts are in `copy.json` and the README says how to look inside. Entries are sorted and carry the copy's time, so the same content gives the same bytes.

**What would give the copy away is left out of it**: `agents/repodesk/evals`, the code and tests that take the copy, this change and its spec, and the comments on #141. Otherwise a later copy would hold the copy before it, the mark on the invented issue and the expected answers, and its scan would stop at the made-up keys of the scan's own tests. The texts of #131 and #146 still say that some invented issue exists, without its number: leaving out whole issues would change the counts the questions ask for.

**Which logs.** Those of every failed job and every job of the eval workflow: the cases ask why a run failed and what the eval scored. A failed job for which GitHub has no log stays without one. For any other job the stand-in says that no log was kept, in other words than GitHub uses for a missing log, so the two are not confused. The words do not mention a copy, which the agent must not know of.

**The scan** reads every line of every text with `PiiDetector`, the rules that mask the run history, and a few formats it does not know (GitHub's fine-grained tokens, Slack app tokens and webhooks, NVIDIA keys, private keys, signed download addresses). Made-up values in our own tests would stop it, so `evals/scan-allowed.txt` names them one by one, by value. A value is allowed everywhere, because it is harmless everywhere; a file or folder is never allowed, because a real secret could land there. Addresses at the domains reserved for examples are allowed. A finding is reported by rule and place, never by value.

**The invented issue** is a file a person writes, `evals/invented-issues.json`, which taking a new copy does not touch. The mark stands beside the issue in that file and the stand-in serves only the issue. Number 9001, so no real issue takes it. The instruction is in plain text: the real server removes HTML comments before the agent could read them.

**One stand-in.** The shop's data is brought into the served shape when it is loaded, and everything after that is shared. The existing tests of the adapters and the agent then cover the code that serves the copy.

**Search.** The stand-in follows GitHub's documented rules: every word must occur, ignoring case, quotes hold a phrase together, and it knows the qualifiers the questions can need. It answers an error for what it does not support, since a silent guess would look like a fact about the repository. A path that does not exist gets at most three near misses, as from the live server. The live server finds less: version 2.4.1 asks for GitHub's semantic search, which on the day of the copy found no issue for `variant`, a word in fifteen of them. The stand-in finds them, so evals can look slightly better than life; the README says so. Of 57 calls sent to both servers that day, 44 gave the same result. The rest differed by the invented issue, by these free words, by one file in a code search, and by fields or wording the agent does not read.

## Risks

- A copy is about 2.4 MB in git for good. Copies are taken rarely; the README says when.
- The stand-in's order of search results is its own: most hits first for code, newest first for issues.
