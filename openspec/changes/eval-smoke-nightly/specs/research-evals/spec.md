## RENAMED Requirements

- FROM: `### Requirement: Eval smoke on the owner's pull requests`
- TO: `### Requirement: Nightly eval smoke`

## MODIFIED Requirements

### Requirement: Nightly eval smoke
An `eval` workflow (`.github/workflows/eval.yml`) SHALL run agent 1's eval every night on `main` and when started by hand, triggered by `schedule` and `workflow_dispatch` only, and never by `pull_request` or `pull_request_target` (owner's decision, 2026-12-18). Its only job SHALL run only in this repository on `refs/heads/main`, SHALL pin every action to a commit SHA, and SHALL take `ANTHROPIC_API_KEY` from the repository secret, in the key check and the eval steps only. The job SHALL fail when the key is empty or only whitespace. The framework loop on Claude SHALL run first and decide the job's result. The hand-written loop on Claude SHALL run after it, even when the first step failed, and SHALL never fail the job. The job summary SHALL show only the `results.md` rows this job wrote, or say that no eval run finished. The job SHALL have a timeout, and a second run SHALL wait for one in progress instead of cancelling it.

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
- **THEN** a test parses `eval.yml` and fails if the triggers, the repository and branch guard, the secret's scope (named three times, in one job), the step order, the action pins, the timeout or the queueing rule is missing

#### Scenario: A loop stops at its cost cap
- **WHEN** a loop stops at the cost cap and writes no row
- **THEN** the job summary does not show that loop's committed row

### Requirement: Agent 1 README evals section
Agent 1's README SHALL hold a runbook for the local eval task and the nightly smoke job, the threshold, the current pass rate and cost per run from the committed `results.md`, known failure modes, agent 1's rule subset as the Agent Engineering Standards list it, and a link to its threat model (AG-R3).

#### Scenario: README matches results
- **WHEN** the pull request that makes the smoke job nightly is merged
- **THEN** the README's pass rate and cost per run match the rows of `evals/results.md` in the same commit
