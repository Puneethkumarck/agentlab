## Why

The research assistant caches only its system prompt and tools, so each later step of a run sends the question, the replies and the tool results again at the full input price. The other three tool loops cache the whole conversation; for the team Slack agent that made an answer 28% cheaper (#205).

## What Changes

- The requests of the research assistant also mark the last question and the last tool result for Anthropic's cache, under both loops and on the fallback model.
- Other providers still get no cache setting.

## Capabilities

### New Capabilities

### Modified Capabilities

- `prompt-caching`: the conversation of a run is marked too, and "unchanged" is read apart from the marks, which move forward

## Impact

`agents/research`: the model options, their tests and the README. No prompt, tool, model or API changes. No paid run: the nightly eval on `main` shows the effect.
