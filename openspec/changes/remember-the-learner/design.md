# Design

## Context

ADR-0002 of the agent settles the way into memory: proposals in the final answer, each with a quote; code checks; a second model check. This change builds everything but that second check, which is #273.

## Decisions

- **The learner's own words are found by code.** Lines that start with `>` and fenced code blocks are taken out of the message, and a quote must stand in one of the pieces that are left. White space and typographic quote marks are levelled before comparing; anything else must match. The model sees `<`, `>` and `&` escaped, so both spellings match. The stored quote is the levelled text.
- **A quote is widened to its whole sentences.** When it is unclear where a sentence ends (an abbreviation, an ellipsis), the quote gets longer, never shorter. The model could cut "an expert" out of "I am not an expert". Code finds the quote and takes the sentences it stands in. These are stored, shown to the learner, and given to the check of #273.
- **Reasons for a refusal** are a closed list, each with its own name in the reply, so a learner and a test can tell them apart.
- **The guards check each proposal alone.** The platform's output guard reads every string of the final answer, and a proposal with an e-mail address would end the turn. ADR-0002 says a refused proposal never fails the turn. So the guard advisor can be told which fields the agent checks itself, and the coach runs the same guards over each proposal. The default stays: everything is checked. The guards' decisions on a proposal are in the audit log like any other. A text that a guard refused, or that no guard looked at, is not repeated in the reply.
- **The model names memories as `m1`, `m2`,** the labels this run was shown, and not by ID. Code maps a label back; one that was not shown is refused.
- **Shown are the newest 30.** All of them are compared when code looks for an identical one.
- **At most five proposals in a turn** are looked at. The others are refused, so one reply cannot flood the memory.
- **Turn and memories are stored by one application service in one transaction.** The model's run is outside it.
- **A deleted memory is gone.** The one it replaced stays superseded and is not shown to the model again; the list shows it, so it can be deleted too.
- **Deleting everything about a learner** deletes their sessions with the log and their memories, in one transaction. It is refused while a turn runs, because that turn would write again.
- **The prompts change in place, as version 1.** No real model has seen them.

- **Forking and deleting everything take turns for one learner,** with a Postgres advisory lock, because both change several sessions.

## API

| Request | Reply |
| --- | --- |
| `GET /v1/learners/{learner}/memories` | every memory, oldest first, with quote, session, turn and times |
| `DELETE /v1/learners/{learner}/memories/{id}` | 204; 404 `AGL-COA-0206` |
| `DELETE /v1/learners/{learner}` | 204, also when there was nothing; 409 `AGL-COA-0204` while a turn runs |

A turn's reply gets `remembered` (ID, kind, statement) and `refused` (kind, statement, reason).

## Risks

- Until #273, a true quote beside a false statement is stored.
- A statement about the subject, which ADR-0002 rules out, is kept out by the prompt only. The check of #273 has to refuse it too.
- An article pasted into the message counts as the learner's words. ADR-0002 accepts this.
