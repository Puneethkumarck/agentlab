## REMOVED Requirements

### Requirement: Workflows name no secret but the eval smoke key
**Reason**: Reading a named repository secret is not a hardcoded key (owner's decision, 2026-12-18, #15). The check now guards against a key written into a workflow.
**Migration**: The requirement "Workflows hold no hardcoded key" replaces it; `noHardcodedKeysInWorkflows` replaces `noSecretsInWorkflows` in `make fast`.

## ADDED Requirements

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
