## Context

A saved run is a list of states, each with all messages so far and with what the run had used and been given. The library can go on from any state that is saved under a new ID (ADR-0004).

## Goals / Non-Goals

**Goals:** see how an answer depends on a step, with the loop, limits and checks of any run.

**Non-Goals:** branching over HTTP, changing the question or a reply of the model, going on with a branch that broke off.

## Decisions

**A changed result runs the step again; it does not rewrite the saved one.** The state after a lookup also says which provisions the model was given, and the law's text is read from the corpus again. With only the message changed, the original provision would stay citable though the branch never saw it. So the branch starts one step earlier, runs the lookups of that step and puts the owner's text in place of one of them. The other lookups give what they gave.

**Changed text cannot be cited.** Code writes the text of a citation from the law, so a citation of made-up text would show words the model did not see. The model is told so and may read the real provision; otherwise the run ends as `INVALID_ANSWER`. To see an answer without a provision, replace its result with one that finds nothing.

**A changed result lets the model look the same thing up again.** A run ends as going in circles when a reply asks for the same lookup as the one before. After a changed result, reading the real provision is new, so the branch forgets the last lookup once. A branch from that branch, as it was, forgets nothing.

**A changed text is held to the limit of a lookup.** The token budget is only checked after a reply, so without a limit one large file could make a single call cost more than a whole question.

**The branch runs in the agent,** behind the same port as a question. The command starts the agent, asks it once and stops it. Starting it for a branch puts the daily clean-up off, or an old run would be deleted before the branch could start from it.

**The changed text is part of the saved state,** so `show` can mark it, and every branch from that branch keeps it and is marked too.

**Only with the same models, prompt and corpus.** What the original was given is read again from the corpus in use.

**A new run ID,** or two runs would share one in the logs.

**The key is checked by the command,** before anything starts. A Gradle condition would also stop `list` and `show`.

## Risks / Trade-offs

- A branch that broke off cannot go on → branch again from the original.
- The original may be deleted before its branch → the branch keeps its name and all it needs.
- Starting the agent also applies its migrations to the database, as any start does.
