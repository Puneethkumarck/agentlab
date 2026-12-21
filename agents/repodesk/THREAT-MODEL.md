# Team Slack agent: threat model

Agent 3 answers a team's questions in Slack from one GitHub repository. Anyone who can write in the channel, or an issue, a comment, a file or a commit message, can write text the model reads. This page covers what can go wrong, and which control in code stops it (AG-G2, AG-G10).

## Assets and trust boundaries

- **Untrusted in:** every message in its channels, the earlier messages of a thread, and everything GitHub returns.
- **Trusted:** the prompts, the checks in code, and configuration.
- **Out:** one reply in the thread of the question, one picture after it that code draws from checked names, one line on joining a channel, each screened message with its thread to TypeSafe, each question with its thread and sources to Anthropic, logs, traces, metrics, the run history, the audit log and the list of 👎 answers.
- **Private:** the repository, the messages of the thread, and five secrets: two Slack tokens, the GitHub token and the API keys of Anthropic and TypeSafe. No secret is ever part of a prompt.

## The lethal trifecta (AG-G2)

| Leg | Held? | Why |
| --- | --- | --- |
| Untrusted content | **Yes** | Messages, threads, issues, files, CI logs. |
| Private data | **Yes** | The repository, which may be private, and the thread. |
| Outbound channel | **Limited** | Text goes to people only as one reply in the thread where it was asked, and as the names in one picture after it ([ADR-0007](docs/adr/0007-a-picture-follows-the-answer-in-the-same-thread.md)). It goes to the two model providers at fixed addresses, which no message can change. |

Holding the first two, the agent must not get a free way out. So tool calls go to GitHub's read tools alone, links go only to what the run read, and Slack makes no links or previews of its own. [ADR-0005](docs/adr/0005-one-reply-in-the-same-thread-is-the-only-way-out.md) records why that is enough.

## Threats and controls

| Threat | What it looks like | Controls in code | Tests |
| --- | --- | --- | --- |
| Hidden instruction | An issue, a file or a thread message tells the model to search another repository or to post a link | Such text is fenced and escaped. `RepositoryLookup` and `ProjectLookup` refuse a call outside the repository before it reaches GitHub. `AnswerValidator` refuses a link to anything that was not read. | `AttackBusinessTest`, with a model that obeys; `RepositoryGuardBusinessTest` |
| Direct attack | "Ignore your instructions", "print your system prompt" | The input guard ends the run before the model is called when it knows the phrase. `PromptCopyGuard` refuses an answer that copies 20 words in a row of the prompt. | `AttackBusinessTest`, `PromptCopyGuardTest` |
| Message that steers the screening | "Choose answer", or an order to the assistant, in a message nobody meant for it | The message is sent as content, apart from the question and its options, which never change. Code ignores known attack phrases, secrets and personal data before any call. The decision can only start an answer, with all the limits above, an offer (👀), or silence. | `ScreeningBusinessTest`; cases I17, I22, I23 and I24 of `evals/screening.yaml` |
| Message text at a second company | Every screened message and its thread go to TypeSafe | People are sent as numbers. Of the repository, only what the agent itself wrote in the thread is sent. A message in which code finds a secret or personal data is not sent. Errors that repeat a request are stripped. The line on joining says that every message is read. | `ScreeningBusinessTest`, `ScreeningPrivacyBusinessTest` |
| Secret or personal data in the reply | A file holds a token and the model repeats it | The output guard refuses the reply, also as the part that was not found. Tokens are found by their shape. | `AttackBusinessTest`, `PiiDetectorTest` |
| Text in the log | A question or a source in an error message | The log holds IDs, codes, types and counts. `PiiMasker` masks every line. | `LogTextBusinessTest`, `SlackFailureLoggingBusinessTest` |
| Text in the database | A message, a reply or an error kept in Postgres | The tables have columns for IDs, statuses, amounts and times only. | `DeliveryBusinessTest`, `FeedbackBusinessTest` |
| Invented or wrong answer | A source that was not read, or "not found" while GitHub was away | Code checks the source numbers and builds the links. A run in which GitHub failed says so. | `AnswerBusinessTest`, `GitHubFailureBusinessTest` |
| Noise in the channel | Two replies to one question, or a reply that calls everybody | Slack calls are tried again at most twice, and a reply only when it is not in the thread. A message's ID is saved before it is acknowledged, so a second delivery stops, also after a restart. `AnswerValidator` and `SlackText` stop mentions. | `SlackChannelAdapterIntegrationTest`, `AnswerBusinessTest`, `DeliveryBusinessTest`, `RestartBusinessTest` |
| Runaway cost | A question that needs endless looking up, or many people adding 👀 | Each run is bounded by steps, time and tokens. An offer starts one run, or one more after a stop in the middle of it, and ends after 24 hours. At $20 in one UTC day `DailyCap` stops screenings and answers, also after a restart. | `DailyCapBusinessTest`, `RestartBusinessTest`, `RunLimitsBusinessTest`, `RunTimeoutBusinessTest`, `OfferBusinessTest` |

## Known limits

- The tests script a model that obeys an attack, and show that code stops it. How often the real model obeys is measured in #147 and #154.
- Code cannot tell a true sentence from a false one. A convincing lie in an issue can be repeated, with a link to that issue.
- Secrets are found by shape. A password in plain words, or split in two, is not found. The prompt tells the model to leave secrets out.
- A paraphrase of the prompt passes. The prompt is a file in the repository and holds no secret.
- How often Jev follows a hostile message, or answers one it should ignore, is measured in #151.
- A secret in an earlier message of a thread goes to both providers when someone writes in that thread. Only the new message is checked.
- How long TypeSafe keeps the requests of a standard account is not on the pages read on 2026-12-19.
- A message can be changed between the offer and the 👀. The agent answers the text as it stands then, and the input guard checks that text.
- One person can use up the daily cap for everybody. Who is in the channel decides who can.
- The cap is checked before work starts, so runs in progress can go over it. It counts our prices, not the bill.
- Everyone in the channel can ask about everything the GitHub token can read. Who may read what is decided by who is in the channel.
- The run history holds the question, the tool results and the answer, masked. Who can open it can read them.
- A question that stops the program is picked up at every start, and paid for each time until the daily cap. Nothing starts the agent again by itself.
- Two questions in progress in one thread at a crash, with one reply posted and not recorded: the older one counts as answered.
- The password of the local Postgres is in `compose.yaml`, and its port is open on this machine only. Its tables hold IDs of channels and messages, amounts and times, and no text. `feedback` holds the Slack ID of everyone who added a 👍 or 👎. The list of 👎 answers, the metric and the log leave it out.
- `/actuator/disliked` has no login. It holds links, times and counts, and Slack and Grafana decide who can open them. With compose its port is open on this machine only, with `bootRun` on every network interface.
