## 1. Spend cap in platform-eval

- [x] 1.1 Test first, `EvalDatasetsTest`: a dataset without `spend-cap-usd`, or with a cap of 0, fails to load naming the cap
- [x] 1.2 `EvalDataset.spendCapUsd` and its validation in `EvalDatasets`; fix the test datasets
- [x] 1.3 Test first, `EvalRunnerTest`: cap $0.10, cases at $0.06, so the run stops after case 2 with `SpendCapExceededException` naming $0.10, $0.12 and 2 of 3, and case 3 never runs; a run under the cap runs every case
- [x] 1.4 `SpendCapExceededException` and the cumulative cost check in `EvalRunner`

## 2. Seed set and the smoke workflow

- [x] 2.1 Seed dataset test: `spend-cap-usd` is 1.00; set it in `seed.yaml`
- [x] 2.2 Test first, `EvalWorkflowTest`: `pull_request` on `main` and no `pull_request_target`; the job condition names the owner and the head repository; the secret only in eval steps' `env`; an empty-key check first; the framework step, then the hand-written step with `if: ${{ !cancelled() }}` and `continue-on-error: true`; the summary step; `timeout-minutes`; `concurrency` with `cancel-in-progress`
- [x] 2.3 `.github/workflows/eval.yml`, and `eval.yml` declared as an input of research's `test` task; the test passes
- [x] 2.4 Narrow the root `noSecretsInWorkflows` check: a workflow may name only `secrets.ANTHROPIC_API_KEY`, only in `eval.yml`; shown failing on a secret in `check.yml` and on another secret in `eval.yml`
- [x] 2.5 Run `make fast`

## 3. Results, README and harness

- [x] 3.1 Run the paid eval locally on both loops (key file) and commit `results.md`
- [x] 3.2 README evals section: runbook (local task and CI job, the secret, the cap), threshold, current pass rate and cost per run from 3.1, known failure modes, agent 1's rule subset, threat model link
- [x] 3.3 `harness.md`: the Evals line (task, cap) and an Eval smoke line (owner-only job, a signal, not a gate); the CI on pull requests line says the merge does not wait for checks
- [x] 3.4 Run `make fast`
