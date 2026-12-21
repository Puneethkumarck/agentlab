## MODIFIED Requirements

### Requirement: Nightly eval smoke
An `eval` workflow (`.github/workflows/eval.yml`) SHALL run agent 1's eval every night on `main` and when started by hand, triggered by `schedule` and `workflow_dispatch` only, and never by `pull_request` or `pull_request_target` (owner's decision, 2026-12-18). Its eval job, the only job that reads a secret, SHALL run only in this repository on `refs/heads/main`, SHALL pin every action to a commit SHA, and SHALL take `ANTHROPIC_API_KEY` from the repository secret, in the key check and the eval steps only. The job SHALL fail when the key is empty or only whitespace. The framework loop on Claude SHALL run first and decide the job's result. The hand-written loop on Claude SHALL run after it, even when the first step failed, and SHALL never fail the job. The job summary SHALL show only the `results.md` rows this job wrote, under the results table's own header, or say that no eval run finished. The job SHALL have a timeout, and a second run SHALL wait for one in progress instead of cancelling it.

#### Scenario: Someone else's pull request
- **WHEN** any pull request, the owner's, another author's or a fork's, is opened or updated against `main`
- **THEN** the `eval` workflow does not run and no step reads the secret

#### Scenario: Manual run on another branch
- **WHEN** someone starts `main`'s workflow by hand on a branch other than `main`
- **THEN** the eval job is skipped and no step reads the secret

#### Scenario: Gated row below threshold
- **WHEN** the framework loop on Claude scores below 80% in a nightly or manual run
- **THEN** the eval job fails

#### Scenario: Hand-written loop fails
- **WHEN** the hand-written loop's step fails
- **THEN** the job's result is decided by the framework step alone

#### Scenario: Workflow file checked offline
- **WHEN** the research unit tests run
- **THEN** a test parses `eval.yml` and fails if the triggers, the repository and branch guard, the secret's scope (named three times, in one job), the scores job without a secret, the step order, the action pins, the timeout or the queueing rule is missing, or if the summary's header differs from the results table's

#### Scenario: A loop stops at its cost cap
- **WHEN** a loop stops at the cost cap and writes no row
- **THEN** the job summary does not show that loop's committed row

## ADDED Requirements

### Requirement: Short eval scores in a job log
After each eval run, scheduled or manual, the `eval` workflow SHALL print the run's scores as the last output of a separate job named `eval scores`, so that the end of that job's log gives them in under 2,000 characters. The scores SHALL be the date, the commit, whether the gated loop passed, and for each loop the number of cases, pass rate, cost per task and the ids of the failed cases. The job SHALL run whatever the eval job's result, SHALL use no secret, permission or action, and SHALL commit nothing. A loop that wrote no row SHALL be named as not finished.

#### Scenario: Both loops finished
- **WHEN** both loops wrote their row and two cases failed in one of them
- **THEN** the scores give both loops' numbers, name the two cases, and say that no case failed in the other loop

#### Scenario: Gate failed
- **WHEN** the gated loop scored below the threshold and its step failed
- **THEN** the scores job still runs, says the gated loop failed, and gives its numbers and failed cases

#### Scenario: Eval did not finish
- **WHEN** a loop stopped before it wrote its row
- **THEN** the scores say that this loop did not finish, without numbers

#### Scenario: Eval job lost
- **WHEN** the eval job ended without giving any scores
- **THEN** the scores job says that there are no scores, that the eval did not finish or its scores were lost, and how the eval job ended

#### Scenario: Every case failed
- **WHEN** every case of both loops failed, in a dataset of 50 cases
- **THEN** the end of the log, with GitHub's timestamps, is still under 2,000 characters, and the scores say how many more cases failed

#### Scenario: Checked offline
- **WHEN** `make fast` runs
- **THEN** the script and the scores job's own command are tested without a paid call
