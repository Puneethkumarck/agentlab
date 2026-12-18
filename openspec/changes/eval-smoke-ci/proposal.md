## Why

Agent 1's eval runs only when the owner starts it by hand, so a pull request can lower the pass rate and still merge. Issue #15 (spec #1, user stories 62 to 65) adds the pull request smoke tier of AG-E12. The job runs on the owner's own pull requests with the API key, gates on the framework loop on Claude, and is protected by a spend cap. The README must also let anyone run and judge agent 1 (AG-R3).

## What Changes

- New `eval` GitHub Actions workflow (`.github/workflows/eval.yml`), triggered by `pull_request` and never by `pull_request_target`. Its one job runs only when the pull request's author is the repository owner and the head branch is in this repository. It reads `ANTHROPIC_API_KEY` from the repository secret, in the eval steps only.
  - **Framework loop on Claude:** the gated step, which fails the job below 80% (12 of 15).
  - **Hand-written loop on Claude:** runs on the same cases. It is reported and never fails the job.
  - Both rows go to the job summary.
- **Spend cap per eval run.** One eval run is one `./gradlew :agents:research:eval`, one loop over the dataset. The dataset carries `spend-cap-usd`, and the runner fails the run, writing no results row, once the cumulative case cost exceeds it. Agent 1's cap is $1.00, against about $0.21 for a normal run. The job adds a timeout and cancels superseded runs.
- **Ollama row dropped.** The owner decided on 2026-12-18 to use Claude only, and the hand-written loop on Claude is the second, reported row (amended on #15). Spec #1's user story 63 is narrowed accordingly.
- **README:** a runbook for the local task and the CI job, the threshold, the current pass rate and cost per run from a fresh run of both loops, known failure modes, agent 1's rule subset, and the threat model link. The `harness.md` Evals line describes the task and the smoke job.

## Capabilities

### New Capabilities

### Modified Capabilities
- `eval-harness`: datasets carry a spend cap; the runner stops at it.
- `ci-gates`: the harness's "CI on pull requests" line says the merge does not wait for pull request checks (owner's decision, 2026-12-18).
- `research-evals`: the seed set's cap; the owner-only pull request smoke job; the README's eval section.

## Impact

`platform-eval` (`EvalDataset`, `EvalDatasets`, `EvalRunner`), `agents/research/evals/seed.yaml` and `results.md`, `agents/research/README.md`, new `.github/workflows/eval.yml` and its unit test, `agents/research/build.gradle` (test input), `docs/agents/harness.md` (the Evals, Eval smoke and CI on pull requests lines). The repository secret `ANTHROPIC_API_KEY` was set by the owner's decision on 2026-12-18. The `check` workflow is unchanged and still reads no secret. The root `noSecretsInWorkflows` check, which rejected any `secrets.` in any workflow, now allows exactly `secrets.ANTHROPIC_API_KEY` in `eval.yml`. That loosens a check, so `harness.md` sends it to the owner before merge.
