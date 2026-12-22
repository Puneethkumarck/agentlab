# Paid eval for the regulation assistant

## Why

The assistant answers since #246, but every test uses a scripted model. Nobody knows how often its answers are right, what one costs, or whether the budget of 60,000 tokens fits. The variants of #249 to #255 need a first row to be compared with.

## What Changes

- One command, `./gradlew :agents:regulation:eval`, asks the 24 questions with the real model, grades the answers and writes `evals/results.md`. It runs only by hand and with a key. No gate and no nightly job runs it.
- Code checks grade the outcome, the provisions cited, the outside act, forbidden words and the path of lookups. A second model judges whether the claims follow from the cited provisions; its verdict is only reported.
- Each question is saved as it ends. A saved run is graded again for free, and a run that broke off goes on with the questions it lacks.
- A few questions can be asked first, to look at before paying for all.
- The token budget is set from the measured runs. The README states the pass rate, the cost and the known failures.
- The saved run of the team Slack agent's eval moves to `platform-eval`, so both agents use one.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `regulation-evals`: adds the paid run, how answers are graded, saved runs and the results table.

## Impact

- `agents/regulation`: test fixtures for the eval, the `eval` task, `evals/questions.yaml` (a judge), `evals/must-cite.yaml` (forbidden words), `evals/results.md`, the README, perhaps the token budget in `application.yml`.
- `platform-eval`: `SavedRun` in the test fixtures. `agents/repodesk` uses it from there; its results do not change.
- Money: at most $3 a run and $10 for the issue, listed run by run in the pull request.
