## Why

On 2026-12-20 a question about the daily cap used all 10 steps of a run and got no answer, although the agent had read what it needed after 12 seconds (#204). Nothing tells the model that its steps run out, or how many it has. "Can you draw how ..." was ignored, because the screening takes it for a request to do work. The owner wants more steps and only finished answers.

## What Changes

- A run of the team Slack agent may take 16 steps and 400,000 tokens. The time limit stays.
- Its prompt says how many steps there are, and to stop once the sources hold the whole answer.
- The platform can tell a model to finish before a limit is reached: in the last three steps, or when three quarters of the tokens or the time are used. The team Slack agent uses it.
- The screening takes a question that asks to draw or show how something here works as a question.
- On the dashboard a share of zero reads 0% instead of "no runs", and the tool error chart ends at 100%.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `platform-final-answer`: the notice before a limit
- `repodesk-answers`: the limits, the whole answer
- `repodesk-screening`: questions that ask for a drawing
- `agent-dashboard`: shares of zero

## Impact

`platform-core` (a new advisor, one question a budget can answer), `agents/repodesk` (settings, prompts v10 and v3, eval cases, README, ERRORS.md), `observability/`. A long run can cost more, about $0.70 instead of $0.30. No new library.
