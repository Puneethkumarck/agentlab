# A turn is stored whole, in Spring AI's session log

Sessions live in Spring AI 2.1's session store (`spring-ai-session-jdbc`), an append-only event log in the shared Postgres (AG-C4). We use its log, its version check and its compaction, and leave out its `ChatClient` advisors. Our engine adapter reads the session before a run. After a run that ended with an answer, it appends the learner's message and the reply together, in the transaction that stores the turn's memories. Any other run stores nothing, so the learner can send the message again.

What is stored is text: no thinking, no tool calls, no memories that were put into the prompt. The full history of each run is its trace, as for every agent (AG-C1, platform ADR-0002).

Measured on 2.1.1 with a scripted model and Postgres 18, 2026-12-22:

- `SessionMemoryAdvisor` runs inside our fallback advisor. One retried model call stored the learner's message twice.
- `ChatModelSummarizer` calls the `ChatModel` directly. Its call has no step, cost, guard or fallback, so we pass the library a summariser of our own that makes the call as a stage of the run.
- The store joins our transaction, and refuses a write that names an old version.

Going back to an earlier turn is a fork: a new session with copies of the turns up to there. The library has no such operation, and the log stays append-only this way.

## Departures

- **jOOQ (platform ADR-0001).** The library reads and writes its three tables with Spring's JDBC client. All our own tables use jOOQ.
- **Flyway owns the schema.** The library can create its tables itself; that is switched off. Our migration holds its SQL, and a test compares the two, so an upgrade that changes the tables fails the build.

- **The last turns stay word for word (AG-C2).** The rule asks for "one summary plus the new turn, nothing older replayed". Above the limit, the coach shows the model a summary and the last four turns, because a learner refers to what was just said ("and the second one?"). The rule protects thinking blocks, which Claude checks against the history. Our earlier turns are text in a new user message, without thinking or tool calls, so there is nothing to check. The limit itself is in tokens, as the rule asks.

## Considered options

- **The library's advisors, ordered outside ours.** They would then store a turn whose run was stopped, or refused by a guard. Rejected.
- **A session table of our own.** We would write the version check, the active view and the compaction boundary again. Rejected.
- **`ChatMemory` with a message window.** It drops facts by age, which AG-C2 forbids. Rejected.
