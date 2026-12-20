## Why

On its first day live, the team Slack agent offered to answer a clear question about the repository instead of answering it, and ignored "Can you explain in diagram" in the thread of its own answer (#200). In the eval the first question was close to even: 0.59 for `answer`, 0.40 for `offer`.

## What Changes

- Screening prompt v2: a question about a part of the system, a model, an error, a setting or a limit is taken to be about the repository, unless it is about another service or system.
- Screening prompt v2: a request about an answer of the agent, in its thread, is a follow-up to answer.
- The screening eval gets 14 more messages: 5 questions, 3 requests about an answer and 6 messages to ignore, 5 of them in a thread with an answer. The bars stay.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `repodesk-screening`: what counts as a question for the agent

## Impact

`agents/repodesk`: the prompt `repodesk-screening/v2.md`, its version in `application.yml`, `evals/`, the recordings and the README. No code and no new dependency.
