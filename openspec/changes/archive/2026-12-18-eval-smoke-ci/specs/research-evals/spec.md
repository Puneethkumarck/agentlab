## ADDED Requirements

### Requirement: Seed set cost cap
Agent 1's seed dataset SHALL set `cost-cap-usd: 1.00`, about five times a normal run of the 15 cases on `claude-opus-5-5`.

#### Scenario: Cap in the seed set
- **WHEN** the research unit tests load `seed.yaml`
- **THEN** its cost cap is $1.00

### Requirement: Eval smoke on the owner's pull requests
An `eval` workflow (`.github/workflows/eval.yml`) SHALL run agent 1's eval on pull requests against `main`, triggered by `pull_request` and never by `pull_request_target`. Its only job SHALL run only when the pull request's author and the actor that triggered the run are the repository owner and its head repository is this repository, SHALL pin every action to a commit SHA, and SHALL take `ANTHROPIC_API_KEY` from the repository secret, in the eval steps only. The job SHALL fail when the key is empty or only whitespace. The framework loop on Claude SHALL run first and decide the job's result. The hand-written loop on Claude SHALL run after it, even when the first step failed, and SHALL never fail the job. The job summary SHALL show only the `results.md` rows this job wrote, or say that no eval run finished. The job SHALL have a timeout, and a newer push to the same pull request SHALL cancel a run in progress.

#### Scenario: Someone else's pull request
- **WHEN** a pull request by another author, or from a fork, is opened against `main`
- **THEN** the eval job is skipped and no step reads the secret

#### Scenario: Gated row below threshold
- **WHEN** the framework loop on Claude scores below 80% on the owner's pull request
- **THEN** the eval job fails

#### Scenario: Hand-written loop fails
- **WHEN** the hand-written loop's step fails on the owner's pull request
- **THEN** the job's result is decided by the framework step alone

#### Scenario: Workflow file checked offline
- **WHEN** the research unit tests run
- **THEN** a test parses `eval.yml` and fails if the trigger, the owner condition, the secret's scope (named three times, in one job), the step order, the action pins, the timeout or the cancel rule is missing

#### Scenario: A loop stops at its cost cap
- **WHEN** a loop stops at the cost cap and writes no row
- **THEN** the job summary does not show that loop's committed row

### Requirement: Agent 1 README evals section
Agent 1's README SHALL hold a runbook for the local eval task and the pull request smoke job, the threshold, the current pass rate and cost per run from the committed `results.md`, known failure modes, agent 1's rule subset as the Agent Engineering Standards list it, and a link to its threat model (AG-R3).

#### Scenario: README matches results
- **WHEN** the pull request that adds the smoke job is merged
- **THEN** the README's pass rate and cost per run match the rows of `evals/results.md` in the same commit
