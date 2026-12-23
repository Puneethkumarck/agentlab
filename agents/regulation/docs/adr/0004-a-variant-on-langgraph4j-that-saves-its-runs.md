# A variant on LangGraph4j that saves its runs in the library's own store

The regulation assistant gets a fourth variant, `langgraph`: the same loop as `graph`, with the same prompt, tools, limits and checks, run by LangGraph4j instead of Spring AI's tool loop. The owner wants to learn LangGraph on an agent whose results are already measured. This is a preference and not a need: the standards make Spring AI's loop the default and allow another only when the control flow is itself a business rule (AG-H5), and here it is not. The owner decided each point below on 22 December 2026.

- **Same loop, no new step.** Two steps, "ask the model" and "run the lookups", and a branch in code that repeats or ends. A check before answering, and fixed steps, were the other choices.
- **LangGraph4j's core and its Spring AI module, not its ready-made agent.** We draw the graph. Every model call and every tool call goes through the platform, as in the other variants.
- **Every run is saved after each step, in LangGraph4j's own Postgres store.** This is an exception to the platform's ADR-0004, for this variant only. The library's store can keep finished runs, which makes it possible to look back at them and to branch from a step; the platform's store deletes them.
- **A client may send an ID to resume by.** The same ID with the same question goes on from the last saved step, or gives the saved answer of a run that has ended. An ID whose run is still going, or that belongs to another question, is an error. Without an ID the run is saved under its run ID.
- **A local command shows a saved run and can branch from any of its steps.** A branch is a new run; the old one stays as it was. Branching calls the model, so it is a third use of the API key beside the eval and the recording, run by the owner.
- **Saved runs are deleted after 30 days,** which a setting changes. They hold what people asked.

## What the results may change

Fixed before the first run, with 12 harder questions added to the 37: six whose answer lies two or more references away, three on dates, three where a similar rule is the wrong answer. Which of them decide is marked before any variant has seen them.

- **`langgraph` counts as equal to `graph`** when it passes at most one question fewer of the 49 and loses none of the deciding ones. It does not become the default even then: it is the same loop with more parts.
- **`graph` against `search`, on the new deciding questions:** if `graph` passes more, the measurement supports the default the owner chose (ADR-0002). If `search` passes more, the owner decides on the default again. If they tie, nothing changes.

## The result

Measured on 22 and 23 December 2026 with Claude Opus 5.5, three runs of each variant on each set of questions ([comparison](../../evals/comparison.md)).

- **`langgraph` counts as equal to `graph`.** Both passed all 49 questions and all 17 deciding ones.
- **`graph` and `search` tie on the six new deciding questions,** 6 of 6 each, so nothing changes and `graph` stays the default. The measurement still does not support it over `search`. With `graph` the model used the graph in 6 of the 18 answers to these questions and otherwise searched again.
- **The provider accepts reasoning that was saved and restored.** Before any graded run, one question was stopped after a step and went on in a newly started agent, which sent the same request, signature included. The question tried first proved nothing, because its replies held no reasoning.
- **The price of the variant is code, not money.** Cost and time are close to those of `graph`, but it needs at least 1,000 lines that `graph` does not, two thirds of them for saved runs. What shared classes got for it is not counted.

## What a trial showed

Run on 22 December 2026 with LangGraph4j 1.9.15, the newest stable release (2.0.0 is in beta), Spring AI 2.1.1, a made-up model and a real Postgres.

- **The module's own message serializer loses the model's reasoning.** It writes text, metadata and tool calls, not the message parts of Spring AI 2.1, and the library copies the state through the serializer between steps, so every run would lose it, not only a resumed one. A serializer of ours that writes the parts keeps them.
- **The module's tool helper calls the tools directly,** past the platform's manager that repairs answers and handles unknown tools. We do not use it.
- **Steps run on the library's own threads** unless the run is given an executor. With one that runs on the caller's thread, they do not leave it.
- **A finished run disappears from the history** unless the graph is told not to release it.
- **Nothing stops two runs under one ID:** kept runs mix their steps in one history. The lock is ours to build, in Postgres.
- **The library's own limit, 25 steps by default, ends a run with an exception.** Ours has to be reached first.
- **Resuming and branching work,** in a new graph and a new store: a run that crashed while running its lookups went on without asking the model again.

## Considered options

- **The platform's store behind an adapter.** One way to save runs, but nothing left to look back at. Chosen first, then rejected by the owner for the library's store.
- **LangGraph4j's ready-made agent.** The least code, but the loop is hidden and the limits would have to be proven from outside. Rejected.
- **No saving.** A run takes about 9 seconds, so asking again is cheaper than resuming. Rejected: saving is what the owner wants to learn.

## Consequences

- What a run knows beside its messages (steps and tokens used, which provisions the model was given in full and when) has to be saved with them. Otherwise a resumed run could not cite what it read before it stopped, and its budget would start again at zero.
- The library's tables are created by our migrations in the agent's schema, not by the library at startup, and deleting old runs is our own SQL. An upgrade of the library can need a migration.
- The saved state is written with Java serialization and is read back only from the agent's own database.
- The four variants no longer differ only in what the model can do. The comparison reports the cost, time and amount of code of this one beside its answers.
