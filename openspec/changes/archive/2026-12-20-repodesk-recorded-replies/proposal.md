# Team Slack agent: recorded replies and the go-live checklist

## Why

The agent's business tests replay model replies a person wrote. The testing standard (AG-X6) asks for replies of the real models on the normal paths. Recording them is paid and the owner's (#154), so everything around that run has to be ready first (#193).

## What Changes

- `./gradlew :agents:repodesk:recordModelReplies` records six scenarios with the real models, over the made-up shop and the stand-ins for Slack and GitHub.
- Replies of both models are recorded: Claude's for the answers, Jev's for the screenings.
- A business test replays whatever is recorded. Until the owner commits the recordings it has nothing to run.
- A checklist in `agents/repodesk/docs/go-live.md` covers the rest of #154: the live questions, the three trials, the evals and the first real channel.

## Capabilities

### New Capabilities

- `repodesk-recorded-replies`: the recording task, what counts as a good recording, and the replay.

## Impact

`agents/repodesk` only: test fixtures, tests, the `eval` source set, `build.gradle`, README. Nothing the agent runs changes.
