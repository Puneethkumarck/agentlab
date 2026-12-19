## Why

The nightly eval's scores are in a job log of about 200,000 characters, in a job summary and in Slack. The team Slack agent can read none of the three sensibly: its GitHub tools reach files, issues, pull requests, CI runs and job logs (#131).

## What Changes

- The `eval` workflow gets a second job, `eval scores`. The last lines of its log are the run's date, commit, verdict, and per loop the pass rate, cost and failed cases.
- The eval task writes the ids of the cases that failed to a file, so the workflow can name them.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `research-evals`: the workflow has a second job without secrets, and a requirement for what it prints.

## Impact

`.github/workflows/eval.yml`, a new script in `.github/scripts`, `ResearchEval` and a small class in `platform-eval`'s test fixtures. The gate, the job summary and the Slack message do not change. Nothing is committed by the workflow.
