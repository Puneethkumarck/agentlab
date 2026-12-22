# Design

## Context

ADR-0001 of the agent settles the store: Spring AI's session log without its advisors, a turn stored whole after an answered run. The answering slice of agent 4 (#246) is the pattern for the loop, the guards, the fallback and the API's outcomes. This design settles what both leave open.

## Decisions

- **The library's repository, not its service.** `DefaultSessionService` gives each session an end after 60 days and takes its time from the system clock. `JdbcSessionRepository` stores what we give it: no end, and times that our code takes from the injected clock. It is declared as a bean of ours; the library's auto-configuration, which can create tables, is not on the class path.
- **One table of our own beside the log**, `learner_session`, written with jOOQ: the learner, when the session was opened and closed, and which run holds it. A partial unique index on the learner of open sessions makes two simultaneous opens collide. The library cannot express this. The log, its version check and its active view stay the library's.
- **A run holds the session before it calls the model.** The log's version check comes only with the write, after the money is spent. So the start of a turn locks our row, refuses when another run holds it, and notes the run and the end of its lease (the run's time limit and a minute). The end of the turn releases it. A crashed run's hold ends by itself. Closing a session that is held is refused too.
  - The platform's `CheckpointStore` could hold a key as well. It would add a second schema and a second row that must agree with "open" and "whose". Rejected.
- **The write and the release are one transaction**, and it does not span the run. It stores only when the run still holds the session, and with the version read at the start. Either failing means nothing is stored and the caller gets an error, never a reply that the session does not hold.
- **The unqualified table names of the library** find the schema through `currentSchema` in the connection's properties, which also applies when a test replaces the URL.
- **Earlier turns are data in the one user message**, fenced and escaped, not replayed as chat messages. The learner's material sits in them, the criterion asks for a fence, and a coach that "said" plain text would contradict the rule that every reply goes through `final_answer`. The turns come before the new message, so the start of the prompt stays equal from turn to turn.
- **The course's list of concepts is in the system prompt**: IDs, titles and what each needs. It is ours, and constant. The notes are read with the tool, so that code knows what the model has read.
- **An answer may name no concept.** "I study in the evenings" gets an answer that teaches nothing; the eval scenarios have such steps. Code cannot tell this from teaching without a source, so the prompt asks for the concepts and the response shows an empty list. The eval measures it.
- **Not found is written by code.** The model names the part that the course does not cover; the reply the learner sees, and that is stored, is a sentence of ours around it. A model that has no source gets no room for a guess.
- **A concept counts when the run read it in an earlier step** than the answer, or a stored turn used it. A read in the same step as the answer came too late to be used.
- **Material is kept apart** from the message, in the event's metadata, so that #272 can refuse memories from it. The concepts, the missing part, the run and the turn's number are metadata too; a turn with a missing part is the one that ended with `NOT_FOUND`.
- **The guards read message and material.** An article that quotes "ignore previous instructions" is refused, although it may be about just that. Rather this than unguarded text from strangers; the eval's scenarios pass the patterns.
- **A valid reply beats a limit.** A step that holds the reply and a read makes the framework's loop go on. When a limit then ends the run, the reply still counts, as in the other agents.
- **The rules on open, closed and held sessions are the domain's** (`SessionState`). The adapter asks it about the locked row, inside the transaction.
- **Learner names** are lower-case letters, digits and hyphens, at most 64, and start with a letter or digit. "Ada" and "ada" would otherwise be two learners.

## API

| Request | Reply |
| --- | --- |
| `POST /v1/learners/{learner}/sessions` | 201 with the session; 409 `AGL-COA-0202` when one is open |
| `GET /v1/learners/{learner}/sessions/{id}` | the session with its turns; 404 `AGL-COA-0201` |
| `POST /v1/learners/{learner}/sessions/{id}/turns` | 200 with the run's outcome; 409 `AGL-COA-0203` when closed, `AGL-COA-0204` when another turn runs |
| `POST /v1/learners/{learner}/sessions/{id}/close` | the closed session, also when it was closed before |

## Risks

- Until compaction (#270), a long session makes each step dearer and then ends in `BUDGET_EXHAUSTED`. Material is capped at 12,000 characters.
- A run can outlive its lease when a model call hangs past the limits. Then its write finds the hold gone, and stores nothing.
