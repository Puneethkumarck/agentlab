## ADDED Requirements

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
