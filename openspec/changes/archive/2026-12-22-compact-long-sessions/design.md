# Design

## Context

ADR-0001 of the agent says that we use the library's log and its compaction, with a summariser of our own that calls the model as a stage of the run. The spec sets the limit (12,000 tokens) and what stays word for word (four turns).

## Decisions

- **The summary is a child run of the turn's run.** A refusal, a guard or a limit would end the run it happens in, and a failed summary must not end the turn. A child run ends alone, and its steps, tokens and cost count in the turn's run. It gets two steps: the call and one repair.
- **Code checks the message with the input guard before it asks for a summary.** The platform's guard advisor checks only a run's first step. A summary before it would take that step, and the message would reach the model unchecked.
- **The size is that of the text the model would see**, estimated by Spring AI's token counter. The library's own trigger leaves out what is in the metadata, and the material is there. The counter is not Claude's, so the limit is approximate.
- **The summary is stored with the turn, in one transaction.** ADR-0001 says that a run without an answer stores nothing. The price: after a failed turn the next one pays for the summary again.
- **The library writes the boundary.** Its window strategy gets the summary that we already have, and returns the events: a boundary that names what the active view holds, and the summary, marked as synthetic. We append them before the turn's events. The library takes the time of these two events from the system clock; nothing reads it.
- **The summary covers the first summary too.** It is written from the previous summary and the turns after it, never from all turns again.
- **Material is left out** of what is summarised, so a text by a stranger does not live on as the session's own memory. The coach's reply about it stays.
- **Code lists the concepts of the summarised turns** beside the summary. A reply may rest on a concept that an earlier turn used, and the model must be able to see which these are.
- **A summary has at most 4,000 characters.** A longer one is refused like a wrong reply; otherwise it could be as long as what it replaces.
- **The prompt asks for about 300 words**, well under the limit, so that a repair is rare.
- **A summary that a guard refuses is in the audit log** under the turn's run, although the turn may end with an answer. That is what happened.
- **The prompts of a turn change in place, as version 1.** No real model has seen them, and no eval has run.

## Departure

AG-C2 asks for "one summary plus the new turn, nothing older replayed". The spec keeps the last four turns, because a learner refers to what was just said ("and the second one?"). The rule protects thinking blocks, which Claude checks against the history. Our earlier turns are text in a new user message, without thinking or tool calls, so nothing is edited that Claude would check.

This is to be recorded in ADR-0001 as well, in a pull request of its own for the owner.

## Risks

- Four turns with long material can stay above the limit. Then every turn asks for a summary of the one turn that left the window. The run's budget still bounds it.
- A summary that holds personal data is refused by the guard, and every later turn tries again. The prompt tells the model to leave such data out.
- What a summary loses is not measured before #278.
