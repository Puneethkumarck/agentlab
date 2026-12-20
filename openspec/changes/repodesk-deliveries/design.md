# Design

## Context

ADR-0002 of the module fixes the order (save, acknowledge, work), the statuses and that no text is stored. The platform's ADR-0004 fixes Postgres and Flyway, each owner with a location and history table of its own. ADR-0001 fixes jOOQ. This design settles the rest.

## Decisions

### The key holds the kind of event

Slack sends a mention as `app_mention` and as `message`, in any order, with the same timestamp. With a key of channel and timestamp, the `message` event, which is ignored, could keep the mention from being answered. The key is channel, timestamp and kind (`mention` or `message`).

### What code can decide is decided before saving

A message that code drops (a bot, an edit, a direct message, no text, no screening key) is saved as `ignored` at once. So everything saved as `received` is worth picking up, and the flags of the event need not be stored. Whether a message mentions the agent needs a Slack call and is checked later, again at a pick-up.

### States

| Status | Set when | At the next start |
| --- | --- | --- |
| `received` | before the acknowledgement | picked up: a mention is answered, a message is screened |
| `ignored` | code or the screening dropped it, or it was deleted | left alone |
| `offered` | before the 👀 is added, with the end of the offer | still open until its end |
| `working` | before the ⏳ is added, or when an offer is accepted | picked up: answered, not screened again |
| `answered` | after the reply, with its timestamp and the run's ID | left alone |
| `failed` | the work ended in a failure, with the timestamp of the reply that said so, if any | left alone |

Accepting an offer is one `UPDATE … WHERE status = 'offered' AND offer_ends_at >= now RETURNING`, made before the 👀 event is acknowledged. Only one of many at once gets the row. Which status may follow which is one table in `DeliveryStatus`, and every update is limited to the rows it allows. `failed` may follow `received` or `working` only, so an offer whose 👀 got no answer from Slack stays open. One whose 👀 Slack refused becomes `ignored` in one step.

Whose 👀 it is must be known before the offer is taken. The agent asks Slack for its own ID once. When Slack does not say, the event is not acknowledged and comes again.

### Finding a reply that was posted and not recorded

A second run writes other words, so the words cannot show whether a question was answered. The timestamp of each reply is saved with its row. Before a pick-up, the agent reads the thread after the question: a message of its own that no row holds is the reply that was not recorded. It is recorded then, and the question is not answered again. A new question in the same thread, answered between a start and the look, can lose its reply to the unfinished one in the same way. Both are in the README.

Pick-ups look one after the other, oldest first, so one found reply counts for one question.

Slack's message metadata would name the question in the reply itself. Slack's pages disagree about the token and the scope it needs, and a post it refuses would lose every reply. Not used.

Two questions in one thread, both in progress at a crash, with one reply not recorded: the older one is taken as answered, which may be the wrong one. Accepted: it needs a crash in the moment between a post and its record.

### Stopping

`SlackSocket.stop` says that the agent is stopping and interrupts the work. From then on no reply is posted, and a failure is not recorded, since the interruption caused it. The row keeps its status and the next start picks it up.

### Postgres goes away

Before the acknowledgement: no acknowledgement, `AGL-RPD-0205` in the log, and Slack sends the event again. The waits are short (2 s for a connection, 5 s for an answer), since they hold one of the socket's threads. After it: the work goes on, since people wait for the reply, and the status is logged as not saved. The next start finds the reply in the thread. An offer that cannot be saved is not made. At start, a Postgres that is away fails the start.

When the save reaches Postgres and only its answer is lost, the second delivery finds the ID and stops, and the question waits for the next start. Accepted.

When the acknowledgement itself cannot be sent, the work starts all the same: the ID is saved, so a second delivery would stop.

### Pick-up after the first connection

The unfinished rows are read before the first connection opens, so no new event is among them. They are worked on once Slack is connected. A question whose thread cannot be read then stays unfinished until the next start.

### One schema per owner

The table is in a schema `repodesk`, with the history table `repodesk_schema_history` and the location `db/repodesk`. Flyway refuses to migrate a schema that holds tables and no history, so two owners in one schema would need `baseline-on-migrate`, which the standards switch off. #98 takes a schema of its own in the same database.

### jOOQ without generated classes

The table is described once by hand in the adapter (`DSL.field` with its type). Generating classes from the migration would need a build step, and the classes would count against the coverage gate, or need an exclusion from it, which is the owner's to allow. With one table of ten columns that buys little; integration tests run every statement against Postgres. Revisit when more tables come (#98, #107, #153).

### Tests

`SharedPostgres` in `platform-test` starts one container per JVM and makes a new database for each context that asks, so no context picks up the rows of another. The business tests empty the table before each test. The evals use the same class.

## Risks

- A question that stops the JVM would be picked up at each start, and paid each time. One run is limited (`repodesk.run`), and nothing restarts the agent by itself.
- Rows are never deleted. One is about 150 bytes.
