# Proposal

## Why

Nothing tells the owner when `main` turns red (issue #127).

## What Changes

- A new workflow, `ci-alert`, posts to the private Slack channel `agentlab-ci` when the `check` workflow fails or times out on `main`, and once when it is green again.
- `check.yml` is unchanged and still reads no secret.

## Capabilities

### New Capabilities

### Modified Capabilities
- `ci-gates`: a red `main` is reported to Slack.

## Impact

- New `.github/workflows/ci-alert.yml` and its tests in `.github/scripts`, run by `make fast`. `harness.md` names the alert.
- One more repository secret in a workflow, `SLACK_CI_WEBHOOK`.
