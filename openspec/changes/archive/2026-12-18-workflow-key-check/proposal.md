## Why

The owner decided on 2026-12-18 (#15) that a workflow may read a named repository secret: `${{ secrets.NAME }}` is not a hardcoded key. The old `noSecretsInWorkflows` check failed on any mention of `secrets` outside one allow-listed line, which guarded the wrong thing. What must never happen is a key written into a workflow file.

## What Changes

- `noSecretsInWorkflows` is replaced by `noHardcodedKeysInWorkflows`, which still runs in `make fast`.
- Any workflow may read a named secret.
- `make fast` fails when a workflow holds a provider key (`sk-ant-…`, `sk-…`, `nvapi-…`), sets a name ending in `KEY`, `TOKEN`, `SECRET` or `PASSWORD` to a literal value, or hands a job every secret (`toJSON(secrets)`, `secrets: inherit`).

## Capabilities

### New Capabilities

### Modified Capabilities
- `ci-gates`: the secrets requirement is replaced by a no-hardcoded-keys requirement.

## Impact

- Root `build.gradle` (the task and the root `fast` task).
- `EvalWorkflowTest` still pins that `eval.yml` reads its key in three steps only.
