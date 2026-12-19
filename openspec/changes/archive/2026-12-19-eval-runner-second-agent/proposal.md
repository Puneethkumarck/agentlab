## Why

The news desk (agent 2) needs the eval runner, but the runner holds a fixed list of agent 1's graders, a grader can only return a failure text, and a case that ran on the fallback model is averaged in with the rest (#91).

## What Changes

- An agent may give the runner its own graders. Without them the runner uses agent 1's, as today.
- A grader may also give named metrics, and the case result carries them.
- An agent may ask for a case that switched to the fallback model to be rerun once. The runner waits, at most a configured time, for the primary model's circuit to be closed. The case result says what happened and what the dropped first run cost.

Not in this change: the news desk's graders, target and table (#96), and how the news desk waits for a closed circuit (see design.md).

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `eval-harness`: agent-supplied graders, case metrics, one rerun after a model switch, and the cost cap that counts the first run.

## Impact

- `platform-eval`: `EvalRunner`, `Grader`, `CaseResult`, new `FallbackRerun` and `PrimaryModel`; the glossary in `platform-core/CONTEXT.md`.
- `agents/research`: no change. Its eval keeps the same graders, gate and table.
