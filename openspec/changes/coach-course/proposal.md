# Proposal

## Why

Agent 5 teaches one course over many sessions (issue #267, spec #266). Everything later, from grounded replies to reviews and mastery, reads the course, so it comes first: written, checked at the start, and visible.

## What Changes

- A new module, `agents/coach`, that starts, reads its course and shows it.
- The course: one YAML file with 12 concepts on building AI agents, each with a note, what it needs first, and two or three questions with key points and a hint. The words are our own.
- A start that stops with a clear message when the course contradicts itself.
- Two endpoints: the list of concepts, and one concept with its note. Neither shows key points or hints.
- A Dockerfile, a compose service on port 8084, the schema `coach`, error codes `AGL-COA-…`, a README; the main README and the drawing of the road.

Out of scope: any model call and sessions (#269), storing anything (#269, #274), asking questions (#274).

## Capabilities

### New Capabilities
- `coach-course`: what the study coach's course holds, when it is refused, and how a caller sees it.

### Modified Capabilities
- `local-stack`: the one command also starts the regulation assistant (missing in the text since #243) and the study coach.

## Impact

- New: `agents/coach`, a service in `compose.yaml`, a line in `settings.gradle`.
- No change to the platform or to another agent's code, and no new library. The research agent's test of the compose file learns the new service. The drawing also shows agent 4 as partly built, which it has been since #243.
