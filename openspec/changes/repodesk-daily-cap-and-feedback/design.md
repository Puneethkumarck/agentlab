# Design

## Context

Every way to an answer goes through `DeliveryHandler`: a mention, a screened message, an accepted offer, a pick-up after a restart. Money is spent in two places: `JevScreenerAdapter` and the model calls of `ToolLoopAnswerAdapter`. ADR-0006 says that the cap has to count screening itself.

## Decisions

**One row per UTC day, added to in one statement.** Money counts for the day on which the call ended. One agent per database, as before.

**Cost is added after each model call, not at the end of a run.** A run that crashes has then still counted, so a question that stops the program at every start reaches the cap too. `RunCostAdvisor` in `platform-core` (AG-H4) sits inside the tool loop, outside the fallback, and reports the cost of the calls that were recorded while it waited. A call that failed or was cut off has no usage and is not counted; nor is a screening that TypeSafe did not answer.

**The cap is asked before work starts, never during it.** So an answer being written is finished, and several at once can go over the cap by what they still cost. Each run is bounded by its token budget.

- Mention: in `DeliveryHandler`, before the ⏳, also at a pick-up.
- Message without a mention that was being answered when the agent stopped: in `DeliveryHandler` at the pick-up, without a notice.
- Message without a mention: in `MessageHandler`, before the screening, without a notice. Once more when the screening said "answer", since it may have spent the last cent; that person did ask, and gets the notice.
- 👀 on an offer: in `OfferHandler`, before the offer is taken. The issue says that only a mention counts as asking once screening has stopped, so there is no notice. The offer stays open and can be accepted the next day, within its 24 hours.

**A question picked up after a restart is under the cap.** It was "already being written", but it starts over and is paid for again. Letting it through would leave open the loop the cap is there for.

**The notice is the reply in the asker's thread.** ADR-0005 allows the agent one reply in the thread, and two fixed things beside it. A message to the whole channel would be a third. The notice is claimed in a table before it is posted: day and channel are the key, and the row names the message it answers, so the same message may try again after a restart. When Slack refuses it or does not answer, the claim goes, and the next person who asks gets it. A delivery that got the notice is `ANSWERED` without a run; one that got nothing is `IGNORED`. So neither is picked up the next day.

**When Postgres does not answer**, spending is kept in memory and added later, and the cap is judged by the last known total. That follows "Postgres goes away during the work": the reply is posted all the same. A stop before Postgres is back loses that amount. When today's total was never read, it counts as nothing: the event was saved a moment before, so this is one question in a small window. A mention held back while Postgres is away cannot claim the notice; it stays unfinished and the next start takes it up.

**Feedback has a row per person, answer and kind of thumb.** Slack delivers events again, and a plain counter would count twice. The row needs the person's Slack ID, the first ID of a person this database holds. It is shown nowhere. Saved before the acknowledgement, as an offer's acceptance is. Only a recorded reply with a run is an answer, so a 👍 on a notice, or on a reply found after a crash, is not saved. One statement checks that and takes over the run ID.

**A gauge, not a counter.** A counter cannot go down. The gauge `agentlab.feedback` asks the table for the number of rows per kind.

**The list is an actuator endpoint of the running agent,** `/actuator/disliked`, plain text, and `make disliked` asks it. The agent has the database and knows the workspace's address (`auth.test`). A Gradle task would need the owner's Slack token and database settings in another process. The port of the compose service is open on this machine only. The list holds links, times and counts.

- Thread link: Slack's documented permalink, `<workspace>/archives/<channel>/p<ts without the dot>?thread_ts=<parent>&cid=<channel>`.
- Trace link: Grafana's Explore with a TraceQL search for the run's ID, which the trace carries as `agentlab.run.id`, from when the message came to when the reply was saved. Tried against the stack's `grafana/otel-lgtm`. No trace ID has to be stored. The stack's Grafana forgets its traces when its container is replaced.

**Emoji names.** Slack's pages show `thumbsup` and, with a skin tone, `thumbsup::skin-tone-6`. They do not say whether events use `+1` and `-1`. Both names are accepted, with and without a skin tone.

## Risks

- A 👍 that Slack delivers again after its removal counts until it is removed again. Slack sends again only what was not acknowledged.
- Prices are settings. A wrong price moves the cap. TypeSafe charges half the list price until 2026-12-31, so screening counts double until then.
- The sum is what we compute, not the provider's bill.
