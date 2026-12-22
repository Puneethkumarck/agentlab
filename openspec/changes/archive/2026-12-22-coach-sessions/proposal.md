# Proposal

## Why

The study coach shows its course but teaches nothing. A learner needs a session: messages, and replies that build on the earlier turns and on the course (issue #269, spec #266).

## What Changes

- A learner opens a session, sends turns with a message and optional material, reads the session and closes it. A learner has at most one open session, and sees only their own.
- A turn is one bounded run of the framework's tool loop. The model can read a concept, and replies through the platform's final answer with the concepts it used. Code checks them.
- A turn is stored whole in Spring AI's session log after an answered or not-found run, and not at all otherwise.
- The compose service gets the Anthropic key.

Out of scope: compaction (#270), forks (#271), memories (#272, #273), reviews (#274, #275), episodes (#277), the paid eval (#278).

## Capabilities

### New Capabilities
- `coach-sessions`: sessions, turns, what the model sees of them, and what is stored.

### Modified Capabilities
- `coach-course`: the coach's environment in the local stack now holds the Anthropic key.

## Impact

- `agents/coach`: new domain, application and engine code, the first two migrations, prompts, error codes, README.
- New dependencies: `spring-ai-starter-model-anthropic` and `spring-ai-session-jdbc`, both managed by the Spring AI BOM.
- `compose.yaml`, the root README.
