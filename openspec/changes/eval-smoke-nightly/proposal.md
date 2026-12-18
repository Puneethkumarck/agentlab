## Why

The owner decided on 2026-12-18 that agent 1's paid eval does not run on pull requests (#15). The smoke tier, the 15 seed cases run once each, runs every night on `main` and whenever the owner starts it by hand. A pull request that changes a prompt, model or tool still runs the eval locally and commits `results.md` (AG-P3).

## What Changes

- The `eval` workflow is triggered by `schedule` (03:17 UTC daily) and `workflow_dispatch`, and never by `pull_request` or `pull_request_target`.
- Its job runs only in this repository on `refs/heads/main`, so a manual run of the workflow on another branch, or a fork's schedule, never reads the key.
- A second eval run waits for the one in progress instead of cancelling it; the concurrency group sits on the job, so a skipped run never takes it.
- The README and the harness doc describe the nightly smoke instead of the pull request smoke.

## Capabilities

### New Capabilities

### Modified Capabilities
- `research-evals`: the eval smoke requirement moves from the owner's pull requests to a nightly and manual run, and the README requirement names the nightly job.

## Impact

- `.github/workflows/eval.yml`, `EvalWorkflowTest`, `agents/research/README.md`, `docs/agents/harness.md`, the comment on `noSecretsInWorkflows` in `build.gradle`.
- About $0.41 a night for both loops; at most $1.00 per loop under the cost cap, plus the one case a loop may overshoot by.
