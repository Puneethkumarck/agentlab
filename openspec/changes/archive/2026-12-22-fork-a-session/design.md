# Design

## Context

ADR-0001 of the agent settles that going back is a fork, a new session with copies of the turns, and that the library has no such operation.

## Decisions

- **A fork closes the learner's open session**, in the same transaction, whether that is the forked one or another. A learner has one open session, and the issue asks that the fork becomes it. When a run holds the open session, the fork is refused with `AGL-COA-0204`.
- **A closed session can be forked too.** Forked after its last turn, it goes on where it ended.
- **The turns are copied with their number, run, time, material and concepts.** The run ID still leads to the trace of the run that wrote the turn.
- **Every summary comes along that covers only copied turns** and leaves at least one to show. The log keeps the older ones, so a fork from far back starts with the summary of its time. Without it, the fork's next turn would summarise all copied turns in one call, and a very long session could never take that turn within its budget.
- **The closing and the opening are one transaction in the adapter**, because only the row lock and the unique index can decide between two requests at once. The times are taken after the lock, so no session is closed before it was opened.
- **Where it came from is two columns of our own table**, the session and the turn. They refer to the session, so a fork's origin cannot be deleted alone. #272 deletes everything about a learner at once.
- **An unknown turn is a 404 with a code of its own**, `AGL-COA-0205`. A turn number below 1 is a malformed request.

## API

`POST /v1/learners/{learner}/sessions/{id}/forks` with `{"afterTurn": 3}` returns 201 with the new session. A session's body gets `forkedFrom`, which is null for a session that is no fork.

## Risks

- Two forks sent at once: the second closes the first one's session. The learner ends with one open session, and all three can be read.
