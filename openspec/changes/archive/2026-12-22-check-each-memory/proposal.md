# Proposal

## Why

Code can prove that the learner wrote the quoted words, but not that the words mean what the model says they mean. "I work with Java" does not make somebody an expert in AI agents (issue #273, ADR-0002 of the agent).

## What Changes

- When code accepts proposals, one more model call decides for each whether its quote supports its statement.
- Statements about how well the learner knows something, and about the subject, are refused with reasons of their own.
- Without a valid verdict, nothing is stored, and the turn still ends with its reply.
- The agent gets a threat model.

## Capabilities

### Modified Capabilities
- `coach-memory`: a memory also needs the verdict of a second check.

## Impact

- `agents/coach`: a new stage with a prompt, more reasons for a refusal, `THREAT-MODEL.md`. A turn with proposals costs one more model call.
