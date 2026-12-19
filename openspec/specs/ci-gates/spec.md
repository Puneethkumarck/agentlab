# ci-gates Specification

## Purpose

Runs the project's fast and full gates in GitHub Actions on every push and pull request, without secrets, so a red build is seen before it merges and the work loop can read the result on `main`.

## Requirements

### Requirement: Fast gate on every push
The `check` workflow SHALL run `make fast` on every push, to any branch, and the run SHALL fail when `make fast` fails.

#### Scenario: Push to a feature branch
- **WHEN** a commit is pushed to any branch
- **THEN** a run of the `check` workflow starts for that commit and runs `make fast`

#### Scenario: Push to main
- **WHEN** a commit lands on `main`
- **THEN** a run of the `check` workflow runs `make fast` on that commit

### Requirement: Full gate on every pull request
The `check` workflow SHALL run `make check` on every pull request whose base is `main`, and the run SHALL fail when `make check` fails.

#### Scenario: Pull request against main
- **WHEN** a pull request against `main` is opened or its head is updated
- **THEN** a run of the `check` workflow runs `make check` on the pull request

#### Scenario: First pull request run is green
- **WHEN** the pull request that adds the workflow is opened
- **THEN** its `check` runs finish successfully

### Requirement: No secrets in CI
The `check` workflow SHALL reference no secret, and `ANTHROPIC_API_KEY` SHALL be absent from the environment of every job.

#### Scenario: Workflow file holds no secret reference
- **WHEN** the workflow file is read
- **THEN** it contains no `secrets.` expression

#### Scenario: A job sees an API key
- **WHEN** a job starts with `ANTHROPIC_API_KEY` set in its environment
- **THEN** the job fails before running any gate

### Requirement: Work loop reads CI by workflow name
The workflow SHALL be named `check`, and `docs/agents/harness.md` SHALL describe how `/issue-to-pr` reads its result on `main` and on pull requests.

#### Scenario: Reading main's result
- **WHEN** `gh run list --workflow check --commit <sha> --json databaseId,status,conclusion,attempt` runs for a pushed commit
- **THEN** it returns that commit's `check` runs

#### Scenario: Harness lines describe CI
- **WHEN** an agent reads the "CI on main" and "CI on pull requests" lines of `docs/agents/harness.md`
- **THEN** they name the `check` workflow and the command for `main`'s result, and say that the merge does not wait for pull request checks because the local full gate decides it (owner's decision, 2026-12-18)

### Requirement: Tests run with provider keys unset
Every Gradle `Test` task SHALL remove `ANTHROPIC_API_KEY`, `OPENAI_API_KEY` and `NVIDIA_API_KEY` from the test JVM's environment, whatever the shell that starts the build holds, so no test reads a real key and the Spring context starts as it does in production with no key set.

#### Scenario: Keys exported in the shell do not reach a test
- **WHEN** the build runs with all three keys exported in the shell
- **THEN** `System.getenv` returns `null` for each of them inside a unit test and inside an integration test

#### Scenario: A startup failure that only an unset key causes fails a test
- **WHEN** `spring.ai.model.decision: none` is removed from the research service's `application.yml`
- **THEN** `HealthIntegrationTest` fails because `openAiDecisionModel` cannot be created without an OpenAI credential

#### Scenario: The decision model switch restored
- **WHEN** `spring.ai.model.decision: none` is in `application.yml`
- **THEN** `HealthIntegrationTest` passes

### Requirement: Workflows hold no hardcoded key
The `noHardcodedKeysInWorkflows` task in `make fast` SHALL pass when a workflow reads a named secret as `${{ secrets.NAME }}`. It SHALL fail, naming the file, when a workflow holds a provider key (`sk-ant-`, `sk-` or `nvapi-` followed by the key), sets a name ending in `KEY`, `TOKEN`, `SECRET` or `PASSWORD` to a literal value, or hands a job every secret with `toJSON(secrets)` or `secrets: inherit`.

#### Scenario: Named secret
- **WHEN** a workflow step sets `ANTHROPIC_API_KEY: ${{ secrets.ANTHROPIC_API_KEY }}`
- **THEN** `make fast` passes

#### Scenario: Key written into a workflow
- **WHEN** a workflow sets `ANTHROPIC_API_KEY: sk-ant-...` or puts that key in a `run` command
- **THEN** `make fast` fails naming the file

#### Scenario: Literal credential
- **WHEN** a workflow sets `GH_TOKEN` or another `*_KEY`, `*_TOKEN`, `*_SECRET` or `*_PASSWORD` to a literal value
- **THEN** `make fast` fails naming the file and the name

#### Scenario: Every secret at once
- **WHEN** a workflow uses `toJSON(secrets)` or `secrets: inherit`
- **THEN** `make fast` fails naming the file

### Requirement: Full gate covers the root checks
`make check` SHALL run everything `make fast` runs, the hardcoded-key check of the workflows and the tests of the workflows' scripts included.

#### Scenario: Broken workflow script
- **WHEN** a test of a script in `.github/scripts` fails
- **THEN** `make fast` and `make check` both fail

### Requirement: Red main alert in Slack
A `ci-alert` workflow SHALL post one message to Slack when a `check` run of a push to `main` fails or times out, with the commit's title and author and a link to the run. It SHALL post one "main is green again" message for the first green run after a red one, and nothing for other runs.

#### Scenario: Main turns red
- **WHEN** a `check` run on `main` ends as failed or timed out
- **THEN** one message names the commit's title and author and links to the run

#### Scenario: Main is green again
- **WHEN** a `check` run on `main` succeeds and the last verdict before it, an earlier attempt's included, was red
- **THEN** one message says that `main` is green again

#### Scenario: Main stays green
- **WHEN** a run succeeds and the last verdict before it was green, or a newer run already has a verdict
- **THEN** nothing is posted

#### Scenario: Red run being rerun
- **WHEN** a run succeeds while the red run before it is being rerun, or after that rerun was cancelled
- **THEN** one message says that `main` is green again

#### Scenario: Old run fails again
- **WHEN** a rerun fails and a newer run on `main` already has a verdict
- **THEN** the message says that an older run on `main` failed, not that `main` is red

#### Scenario: Cancelled run in between
- **WHEN** a run succeeds after a cancelled run that followed a red one
- **THEN** one message says that `main` is green again

#### Scenario: Other branches and pull requests
- **WHEN** a `check` run of another branch or of a pull request ends, a fork's branch named `main` included
- **THEN** nothing is posted

### Requirement: The alert runs no code from the commit it reports
The `ci-alert` workflow SHALL check out nothing and use no action, SHALL have read access to Actions only, and SHALL treat the commit's title and author as data. The webhook URL SHALL come from the repository secret `SLACK_CI_WEBHOOK` and SHALL never be printed. An alert that cannot be sent SHALL fail the `ci-alert` run.

#### Scenario: Hostile commit title
- **WHEN** a commit title or author holds shell commands, quotes, or a Slack mention or link
- **THEN** no command runs and the message mentions nobody

#### Scenario: Slack fails
- **WHEN** the secret is empty or not a Slack webhook URL, or Slack refuses the message
- **THEN** the run fails and its log does not hold the webhook URL
