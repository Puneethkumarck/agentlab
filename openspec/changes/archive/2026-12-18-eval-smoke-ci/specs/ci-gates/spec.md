## ADDED Requirements

### Requirement: Workflows name no secret but the eval smoke key
The `noSecretsInWorkflows` task in `make fast` SHALL fail when any workflow file mentions `secrets` in any form, except `secrets.ANTHROPIC_API_KEY` in `eval.yml`.

#### Scenario: Secret in the check workflow
- **WHEN** `check.yml` mentions `secrets.ANTHROPIC_API_KEY`
- **THEN** `make fast` fails naming `check.yml`

#### Scenario: Another form in the eval workflow
- **WHEN** `eval.yml` passes `secrets: inherit`, `toJSON(secrets)` or another secret
- **THEN** `make fast` fails naming `eval.yml`

## MODIFIED Requirements

### Requirement: Work loop reads CI by workflow name
The workflow SHALL be named `check`, and `docs/agents/harness.md` SHALL describe how `/issue-to-pr` reads its result on `main` and on pull requests.

#### Scenario: Reading main's result
- **WHEN** `gh run list --workflow check --commit <sha> --json databaseId,status,conclusion,attempt` runs for a pushed commit
- **THEN** it returns that commit's `check` runs

#### Scenario: Harness lines describe CI
- **WHEN** an agent reads the "CI on main" and "CI on pull requests" lines of `docs/agents/harness.md`
- **THEN** they name the `check` workflow and the command for `main`'s result, and say that the merge does not wait for pull request checks because the local full gate decides it (owner's decision, 2026-12-18)
