## Why

The owner asked for another name for the team Slack agent than `teamqa`, in every place (#161).

## What Changes

- The agent is called `repodesk`: like `newsdesk`, and it says what the agent answers from, the team's repository. This covers the module, package, application, jar, image user, compose service, documents and specs.
- **BREAKING**: error codes start with `AGL-RPD` instead of `AGL-TMQ`. The codes appear only in the log.

## Capabilities

### New Capabilities

None. `teamqa-slack-mentions` becomes `repodesk-slack-mentions`, with the same requirements.

### Modified Capabilities

None: only names change, so this change has no spec deltas.

## Impact

`agents/teamqa` moves to `agents/repodesk`. The host port stays 8082. Archived changes keep the old name.
