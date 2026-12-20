# Coding harness

## Standards

Code, build and tests follow the shared engineering standards, plus the Agent Engineering Standards for everything a model, a prompt or a tool call touches. They are Claude artifacts. A Markdown copy of each sits in `docs/agents/standards/` in the main checkout, which git ignores; from a worktree, read it at `$(git rev-parse --path-format=absolute --git-common-dir)/../docs/agents/standards/`. Each file's first line names its artifact, revision and the date it was copied. Whoever edits a standard refreshes its copy: export it as Markdown with the Claude Docs connector, then run `bin/save-standards.py` on the session's transcript.

| Area | Standard | Local copy |
| --- | --- | --- |
| Index and precedence | [Engineering Standards](https://claude.ai/artifact/E71vc1FPGtD4c1MWkPy1Ef) | `engineering-standards.md` |
| Layers, flows, building blocks | [Architecture Standards](https://claude.ai/artifact/5mwpdRjK5yjvdTnjgX74mE) | `architecture-standards.md` |
| Modules, build files, versions, configuration | [Project Structure and Build Configuration](https://claude.ai/artifact/PHT21RnVf3UCc4NXuZQeR1) | `project-structure-and-build-configuration.md` |
| Code style | [Coding Standards](https://claude.ai/artifact/3njNEGsu5wh6C72w3WUGoa) | `coding-standards.md` |
| Tests | [Testing Standards](https://claude.ai/artifact/8vnrhprzF3QPsLDKuyeatr) | `testing-standards.md` |
| Models, prompts, tools, loops, evals | [Agent Engineering Standards](https://claude.ai/artifact/GguXxQMjYpgBJ2tmVdSC8j) | `agent-engineering-standards.md` |

The base standards were written for crypto-swap's payment services; the Agent Engineering Standards' "How the base standards apply" table says which parts carry over. Precedence: an ADR in `docs/adr/` wins over the Agent Engineering Standards, which win over the base standards. Where a standard and a check disagree, the check is what holds.

## Commands

- `make fmt`: format (Spotless).
- `make fast`: format check, static checks (Error Prone and NullAway in `compileJava`), unit and architecture tests, and the tests of CI's Python scripts (`.github/scripts`, needs `python3`). Run before ending a turn.
- `make check`: everything in `fast` plus integration tests and coverage verification. Run before a merge.

No test calls a paid API, and no test reads a real `ANTHROPIC_API_KEY`.

## Work loop

`/issue-to-pr` (`.claude/skills/issue-to-pr/`) takes one `ready-for-agent` issue from pick to merged pull request. `/loop /issue-to-pr` repeats it until no issue is eligible.

- **Model:** the run uses `claude-opus-5-5`; reviewers in step 4 use `claude-fable-5-2` (Agent tool `model: fable`), so the review is not by the model that wrote the code.
- **Fast gate:** `make fast`: format, static checks, unit and architecture tests.
- **Full gate:** `make check`: everything above plus integration tests and coverage. Runs once per issue, in step 7. Paid model evals are not part of it.
- **Evals:** `./gradlew :agents:research:eval` runs agent 1's seed set (`agents/research/evals/seed.yaml`) against the real model and live tool APIs. It writes `agents/research/evals/results.md` and fails under the dataset's pass-rate gate, or once the run's cost passes the dataset's `cost-cap-usd`. It needs `ANTHROPIC_API_KEY` and is skipped without it, and neither gate runs it. When the dataset names a judge and the provider is Anthropic, each answered case is also judged for groundedness on `claude-sonnet-5-5`, report-only until #34 calibrates it; each verdict and the judge's input go to `build/eval-transcripts/<loop>/<case>.judge.json`. `CHAT_MODEL` and `RESEARCH_LOOP` pick the row. `./gradlew :agents:newsdesk:eval` grades agent 2's variants on the labelled fixture days (`agents/newsdesk/evals/fixture-days.yaml`) and writes `fixture-days-results.md` beside it, under the same key and cost-cap rules; it runs locally only, never nightly. `./gradlew :agents:repodesk:eval` asks agent 3 the questions of `agents/repodesk/evals/questions.yaml` over the frozen copy, also locally only; `--args="build/eval-runs/<run>"` grades a saved run again for free. `./gradlew :agents:repodesk:screeningEval` scores its screening of channel messages under `TYPESAFE_API_KEY`, in the same way.
- **Model recordings:** research's happy-path business tests (exchange rate, weather, Wikipedia, multi-tool, not found, poisoned page) replay real `/v1/messages` reply bodies from `agents/research/src/businessTest/resources/recordings/`, each stamped with its model ID and date (AG-X6); stop and fault paths stay scripted. `ANTHROPIC_API_KEY=... ./gradlew :agents:research:recordModelReplies` refreshes them (`--args=<scenario>` for one) against the real model, with the tools on the business tests' WireMock stubs under the fixed clock; a scenario that does not reach its outcome along its tool path, from the pinned model with no repair or reminder step, keeps its old recording and fails the task. It costs a few cents, is skipped without the key, and neither gate runs it. Refresh after a model ID change, a Spring AI or Anthropic SDK upgrade, or a change to a scenario's question or stubs, then run the business tests under both loops and commit the recordings; the tests read the answer text and call count from the recording, so a refresh needs no test edit. The news desk has the same task, `./gradlew :agents:newsdesk:recordModelReplies`, for its five fixture-day scenarios (`agents/newsdesk/README.md`, Recorded model replies); refresh it also after a change to a prompt version or the digest's schema. A recording that holds stage data (`requests`) is replayed by stage, input and occurrence, and a request it does not hold gets a 400 that names its stage and input, which `AnthropicStubs.failOnUnrecordedRequests()` turns into a test failure (the news desk's `BusinessTest` calls it after each test); one without is replayed in order.
- **Eval smoke:** the `eval` workflow (`.github/workflows/eval.yml`) runs the task every night at 03:17 UTC on `main` and on a manual run (`gh workflow run eval`), with the `ANTHROPIC_API_KEY` repository secret. It never runs on a pull request (owner's decision, 2026-12-18). The framework loop on Claude decides the job, and the hand-written loop is reported in the job summary. Both go to the Slack channel `agentlab-evals` (`SLACK_EVALS_WEBHOOK` repository secret). A red nightly blocks no merge and `/issue-to-pr` does not read it. A pull request that changes a prompt, model or tool runs the eval locally and commits `results.md` (AG-P3). This is the smoke tier run nightly; the standards' nightly tier (50+ labelled cases, three runs each) is a later ticket (AG-E8, AG-E10).
- **CI on main:** the `check` workflow (`.github/workflows/check.yml`) runs `make fast` on every push, to any branch. Step 1 reads `main`'s result with `gh run list --workflow check --commit "$(git rev-parse origin/main)" --json databaseId,status,conclusion,attempt`, and a failed run's log with `gh run view <databaseId> --log-failed`. The `ci-alert` workflow tells the Slack channel `agentlab-ci` when a run on `main` fails and when `main` is green again (`SLACK_CI_WEBHOOK` repository secret).
- **CI on pull requests:** the same `check` workflow runs `make check` on every pull request against `main`, with no secrets. Step 8 does not wait for it: the local full gate decides the merge (owner's decision, 2026-12-18). A failed check found later is handled like a red `main`.
- **Dependency updates:** the Mend Renovate app opens them on Mondays, as `.github/renovate.json5` says, and lists them in the Dependency Dashboard issue. It merges nothing: each pull request needs a passing `make check` and a person's merge. Renovate sets the assignee and the `dependencies` label, not the milestone, project or `Closes` line. A Spring AI update also needs refreshed model recordings (above). `pgvector/pgvector` in `SharedPostgres` (`platform-test`), which must match `compose.yaml`, and the Java version are updated by hand.
- **Standards:** the table under Standards above, with the copies in `docs/agents/standards/`.
- **Learnings cap:** 40 entries in `docs/agents/learnings.md`, not counting `check pending` ones. Over it, the next run curates down to 30.
- **Upstream reports:** a defect or limitation a run finds in a third-party library, SDK or API is written up for its maintainers in `docs/upstream/`, in the form `docs/upstream/README.md` gives (`/issue-to-pr` step 5).
- **Rules from learnings:** the `## Rules from learnings` section below, at most 15 lines, which `/issue-to-pr` step 5 and `/curate-learnings` maintain.
- **Run log:** one JSON line per issue and day, appended to `$(git rev-parse --path-format=absolute --git-common-dir)/issue-to-pr/runs.jsonl`, which no commit holds.
- **Changes to the harness itself:** a run merges its own new or sharpened `learnings.md` entries, deletions of stale entries, and new checks, since a new check only makes the gate stricter. Anything that edits `## Rules from learnings`, a standard or an ADR, or removes or loosens a check (deleting a test, raising a threshold, adding a suppression), goes to a pull request labelled `ready-for-human` instead of being merged.
- **Issue and pull request fields:** every issue and pull request carries all of these, so none is left blank in GitHub's sidebar.
  - **Assignee:** this account (`@me`).
  - **Milestone:** the parent spec's milestone, one per spec and named for what it delivers, such as `Platform and agent 1 (research assistant)` (spec #1). Work is scoped by capability, never by day. A pull request takes its issue's milestone, and an issue a run creates takes the milestone of the issue in hand.
  - **Type label:** `enhancement` for a feature, `bug` for a fix or a red `main`, `documentation` for docs only; triage labels (`ready-for-agent` and the rest) stay on issues only.
  - **Project:** the `AgentLab` user project (owner `Puneethkumarck`, number 2). Set its Status with `.claude/skills/issue-to-pr/project-status.sh <url> "<Todo|In Progress|Done>"`, which also adds the item.
  - **Development link:** the pull request body starts with `Closes #<n>`. Reviewers: none, since the owner cannot request a review of their own pull request.
- **Pull request summary:** `/pr-artifact`: an Assessment and a Code Tour in the pull request's Artifacts tab. Reviewers turn on Feature preview, Pull Request Artifacts to see the tab.
- **Slack artifact feed:** `/pr-artifact` posts a pull request's first artifacts to `agentlab-artifacts`. After creating a Claude artifact about AgentLab (not on an update), run `python3 .claude/skills/pr-artifact/slack.py "<title>" <url>`.

## Rules from learnings
