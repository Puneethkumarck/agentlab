# Every Slack message is recorded in Postgres before it is acknowledged

Slack sends an event again when it was not acknowledged in time, and never again once it was. So without a record of our own, one question can be answered and paid for twice, or be lost for good when the agent restarts while working on it. The agent therefore saves each message's Slack ID and status (received, ignored, offered, working, answered, failed) in a small Postgres table, then acknowledges the event, then works. A second delivery finds the ID and stops. On start, the agent picks up what is still unfinished.

The table holds IDs and statuses, never message text. The thread stays Slack's, and is read again for each answer.

## Considered options

- **Remember recent IDs in memory.** No database, but a restart loses every question in progress, and nobody is told. Rejected.

## Consequences

- The agent needs the Postgres and Flyway set-up ADR-0004 decided, with a location and history table of its own.
- A picked-up question starts over, so its first attempt is paid for twice.
- A crash between posting an answer and saving "answered" could post it twice. Before it answers a picked-up question, the agent looks in the thread for its own reply.
