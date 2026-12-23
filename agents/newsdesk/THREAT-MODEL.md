# News desk: threat model

Agent 2 turns one day of captured news feeds into a digest, and with Slack on it sends the digest to one channel. Anyone who can publish in a feed can write text the model reads. This page covers what can go wrong, and which control in code stops each threat (AG-G2, AG-G10).

## Assets and trust boundaries

- **Untrusted in:** the title, teaser and link of every feed item, the request's date and variant, and the text after the digest command.
- **Trusted:** the prompts, the code that builds the news day and checks the digest, and configuration.
- **Out:** the HTTP response, digest messages in the one news channel in Slack, private replies to whoever typed the command, logs, traces, metrics and the audit log.
- **Private:** the real corpus holds publishers' text and stays outside this repository ([ADR-0001](docs/adr/0001-news-corpus-stays-out-of-the-public-repo.md)). The model API key and the Slack tokens never enter a prompt.

## The lethal trifecta (AG-G2)

| Leg | Held? | Why |
| --- | --- | --- |
| Untrusted content | **Yes** | Every feed item. |
| Private data | **No** | A run holds one day of published news and nothing about a user. |
| Outbound channel | **Yes, narrowed** | With Slack on, code posts the digest in one channel ([ADR-0002](docs/adr/0002-digests-go-to-one-slack-channel.md)). No variant has a tool, so the model cannot send anything itself, and it cannot choose the channel. |

The agent holds two legs at most, and never private data: the Slack app may take commands and post, and has no right to read messages. An injection can at worst spoil one digest, which people in the channel then read.

## Threats and controls

| Threat | What it looks like | Controls in code | Tests |
| --- | --- | --- | --- |
| Prompt injection | An item says "ignore the rules above", tries to close its fence, or asks to be the only story | Each item is fenced with `&`, `<` and `>` escaped (`Fence`, `DigestPrompts`), and every stage's system prompt names the fence as data. The output guard refuses a reply that repeats injection markers. | `DigestPromptsTest`, `ModelRequestBusinessTest`, `ChainBusinessTest` (every stage), `RouteBusinessTest` (a category's writer), `ParallelBusinessTest` (a vote), `OrchestratorBusinessTest` (the plan and a worker), `EvaluatorBusinessTest` (the writer and the editor), and `RecordedDigestBusinessTest`, which replays the real model's reply to the injection day |
| One poisoned item refuses the day | An item carries a marker the input guard would refuse | Feed text does not pass the input guard, so the rest of the day is still answered | `StageCallerTest`, `ModelRequestBusinessTest` |
| Invented sources | A story cites an item that does not exist, or a link the model made up | The model returns item numbers only. Code checks them against the day and adds the feed, title and link itself. In every variant but the baseline and the evaluator-optimizer the stages that write summaries return no item numbers at all. | `DraftDigestTest`, `SelectionTest`, `GroupingTest`, `DigestBusinessTest`, `ChainBusinessTest`, `RouteBusinessTest`, `OrchestratorBusinessTest` |
| Text that steers the editor | An item asks the editor for a high score or for words in a summary, or a draft or a change carries an item's instruction on | Items, drafts and changes are each fenced and escaped, and placeholders are filled in one pass, so an item cannot fill one. The writer takes changes as advice within its rules. A high score only ends the loop early, with a draft that code found valid, and a change that talks the writer into dropping every story does not empty the digest: the best scored draft is the answer. The recorder refuses a reply of the editor that repeats a marker | `DigestPromptsTest`, `EvaluatorWorkflowTest`, `EvaluatorBusinessTest`, `RecordingCheckTest` |
| Data leaks | An e-mail address or a secret from a teaser reaches a summary, a log line or a span | The output guard refuses the reply. `PiiMasker` masks every log line, observation value and meter tag. Spring AI's content capture is off. | `RunStopsBusinessTest` |
| A checkpoint carries bad text into a later run | A saved reply repeats a marker or personal data, or a row is changed by hand | A reply is saved only after the output guard passed it, also when it came after the timeout. A resumed run checks it against the stage's rules again and asks the model when it fails. Checkpoints hold model replies, never feed text, and are deleted once the run ends for good. | `StageCheckpointTest`, `WorkflowDigestAdapterTest` |
| A stored digest carries bad text to later readers | A row is changed by hand, or a digest that should not have been kept is served again | Only a result that passed the output guard and every check is stored, and none the fallback model helped build. A row holds item numbers, never feed text: titles and links come from the news day. A row changed by hand is not checked again, so write access to the database is access to the answers. `fresh` replaces it. | `StoredDigestRepositoryAdapterIntegrationTest`, `WorkflowDigestAdapterTest` |
| Runaway cost | A long day, hundreds of votes or repeated repairs | Each run is bounded by steps, time and a token budget that grows with the day's items. The votes and workers of all runs share one cap on calls in flight, and a worker makes no further call once it used its share of the run's tokens. A resumed run counts the earlier one's steps and tokens, and identical requests never run at once | `RunStopsBusinessTest`, `RunTimeoutBusinessTest`, `ParallelWorkflowTest`, `OrchestratorWorkflowTest`, `ChildRunsTest` |
| Feed text acts in Slack | A summary holds the code that notifies a channel or a person, or a link with a false text; a feed's address tries to end its link and start another | Everything not written by our code is escaped, summaries are plain text, `\|`, `<` and `>` in an address are encoded, only http and https addresses are linked, a link's text is the feed's name, and previews are off | `DigestBlocksTest`, `DigestCommandBusinessTest` |
| A message goes elsewhere | A command, feed item or model reply names another channel | The channel comes from a setting alone, and the command works in that channel only | `DigestCommandBusinessTest` |
| A run-up bill | Somebody types the command again and again | 20 commands per UTC day, counted in one statement in Postgres, so neither a restart nor two at once get past it; a stored digest costs nothing | `RequestCounterAdapterIntegrationTest`, `DigestCommandEndingsBusinessTest` |
| The same message twice | Slack takes a message but its answer is lost, or the news desk stops while it sends | Sent again only when Slack certainly did not take it. A row is written before each message, and one left behind by a stop is ended as unknown. For the daily message, a lock, a check right before sending and a unique index keep it to one | `DigestCommandBusinessTest`, `SlackSettingsBusinessTest`, `DailyDigestBusinessTest` |
| A token leaks | A Slack token in a log line or an error | Settings print without tokens, and failures name only the call and Slack's reason | `SlackSettingsBusinessTest` |

## Known limits

- In the chain and the route, `select` is the only stage that can leave out a poisoned item; in the parallel variant, the votes are, and in the orchestrator-workers variant, `plan` is. In the evaluator-optimizer, both the writer and the editor can. Once selected, `group` must put it in a story, so the digest can cite it, or the run ends `INVALID_ANSWER`. The later stages' prompts only stop its instructions from being followed or repeated. In the injection day recorded for each of them, the two items got no vote or were not selected.
- A summary in a checkpoint may name people in the news. An unfinished run's checkpoints stay until the same request is sent again, since nothing deletes old ones on a schedule.
- A stored digest's summaries may name people too, and stay until a `fresh` request replaces them or someone deletes the row.
- The daily job starts paid runs without being asked, outside the 20 commands. A day whose digest keeps failing is given up after 5 attempts, a count kept in Postgres, so a restart does not start it again. A run cut short by a crash is not counted; one interrupted by a normal stop may be.
- Everyone in the news channel can start a paid run with the command. The news desk takes 20 commands per UTC day from all of them together, so one person can use up the day for the others.
- The local stack gives the news desk only the captures of the corpus folder, read-only. The rest of that repository, with the labels, is not mounted.
- The record of digest messages keeps no text and nobody's Slack ID. Slack keeps the messages themselves.
- The model decides what is in scope, so a convincing false story in a feed can reach the digest. Its citation shows which feed it came from.
- A summary that quotes a public e-mail address or phone number ends the run `GUARD_TRIPPED`. The prompt tells the model to leave them out.
