## Context

`LangGraphLoop` runs two nodes, `ask` and `look-up`; the run itself (`AnswerRunContext`) is a mutable object beside the graph's state. Read from LangGraph4j 1.9.15: the graph saves once after the start and after each node, not after a node that throws; the Postgres store keeps no cache, takes one lock per store for each read or write, and uses unqualified table names. The question already sits in the save after the start, before the guard runs in the first `ask`.

## Goals / Non-Goals

**Goals:** a stopped run goes on, on any instance, without paying twice and without losing what it knew.

**Non-Goals:** a lock per ID (#312: two requests at once can mix until then), deletion (#313), looking back (#314).

## Decisions

**The state holds everything a run knows.** Each node returns, beside the messages, one JSON value with the run's own state: run ID, steps, tokens, last step, fallback model and its reasoning, given pieces with their first step, shown texts, repair used, answer. It commits together with the messages. Provisions are saved as addresses and read again from the corpus, which the version check keeps the same.

**One model call per `ask`.** The reminder moves from an advisor inside the call to the graph: the reply and the reminder become messages, and the edge leads back to `ask`. The requests stay byte for byte the same, and each reply is saved. Keeping the advisor would lose the first of two replies when the second call fails.

**Time.** A run that is out of time must not look finished.
- A small advisor below the run budget remembers the raw reply. When the budget says `TIMEOUT` and there is a reply, `ask` returns the state from before the call plus that reply, so the usage is counted only when it is used. The next `ask` interrupts the graph.
- After going on, the same advisor hands out the kept reply instead of calling the model. Guard, budget and refusal rules then see it like any other.
- Without a reply, `ask` interrupts at once. An interrupted node is not saved, and the library logs no error for it.
- Rejected: letting the platform return late replies in tool loops. It would change `graph` too.

**An end is saved as an outcome.** The node that ends a run stores the outcome itself. A repeated request is answered from it before the graph is touched, without today's corpus.

**The guard runs before the first save,** by the platform's `Guardrails`, and the first `ask` leaves its own check of the question out, so the audit log keeps one entry. A resumed run is not checked again: only a question that passed is ever saved.

**`saved_run`** holds the ID, a hash of the question and the sorted acts, the versions and when it began. The versions are the model, the prompt versions, the corpus hash and the format of the saved state. #312 adds the lease.

**Table names.** The agent's connections get `currentSchema=regulation,public`. `public` holds pgvector. Rejected: a second pool for the library, for more parts and connections.

**The store's lock** makes saves of parallel runs wait for each other, for milliseconds each. Accepted at this agent's load.

**The database fails during a run:** a step that cannot be saved ends the run with an internal error, and it can go on from the last save. (A lookup that cannot reach the database is a tool error for the model, as in `graph`.)

**The run ID stays the same after going on,** so the ID in a 503 and in the logs leads to one run. A crash leaves the first part without a run summary.

## Risks / Trade-offs

- A crash between a reply and its save loses that reply → inherent; at most one step.
- The saved state is Java serialization, bound to the versions of Spring AI and LangGraph4j → the format number in the versions; raise it with an upgrade that changes it. An ended run from before may then not be readable; it is deleted after 30 days.
- The conversation is saved again after each step → at most about 20 saves of a bounded size.
