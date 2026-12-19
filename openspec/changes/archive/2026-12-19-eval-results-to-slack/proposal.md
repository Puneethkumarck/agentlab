# Proposal

## Why

The nightly eval writes its results to the job summary only, so a drop in quality or a rise in cost is seen only by someone who opens GitHub (issue #126).

## What Changes

- After each eval run the `eval` workflow posts one message to the private Slack channel `agentlab-evals`: each loop's pass rate, groundedness, cost per task and p95 latency, whether the gated loop passed, and a link to the run.
- A loop that wrote no row is named as not finished, and no committed number is shown for it.
- The message is built by a script with its own tests, which `make fast` runs.

## Capabilities

### New Capabilities

### Modified Capabilities
- `research-evals`: the nightly eval reports its results to Slack.
- `ci-gates`: the full gate runs the root checks that the fast gate runs.

## Impact

- `.github/workflows/eval.yml`, a new `.github/scripts/eval_slack.py`, the root `build.gradle`, agent 1's README and `harness.md`.
- A second repository secret in the workflow, `SLACK_EVALS_WEBHOOK`. `check.yml` is unchanged.
