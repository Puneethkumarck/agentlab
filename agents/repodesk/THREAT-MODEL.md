# Team Slack agent: threat model

Agent 3 answers a team's questions in Slack from one GitHub repository. Anyone who can write in the channel, or an issue, a comment, a file or a commit message, can write text the model reads. This page covers what can go wrong, and which control in code stops it (AG-G2, AG-G10).

## Assets and trust boundaries

- **Untrusted in:** the question, the earlier messages of its thread, and everything GitHub returns.
- **Trusted:** the prompts, the checks in code, and configuration.
- **Out:** one reply in the thread of the question, logs, traces, metrics, the run history and the audit log.
- **Private:** the repository, the messages of the thread, and four secrets: two Slack tokens, the GitHub token and the model's API key. No secret is ever part of a prompt.

## The lethal trifecta (AG-G2)

| Leg | Held? | Why |
| --- | --- | --- |
| Untrusted content | **Yes** | Questions, threads, issues, files, CI logs. |
| Private data | **Yes** | The repository, which may be private, and the thread. |
| Outbound channel | **Limited** | The only way out is one reply in the thread where it was asked. |

Holding the first two, the agent must not get a free way out. So tool calls go to GitHub's read tools alone, links go only to what the run read, and Slack makes no links or previews of its own. [ADR-0005](docs/adr/0005-one-reply-in-the-same-thread-is-the-only-way-out.md) records why that is enough.

## Threats and controls

| Threat | What it looks like | Controls in code | Tests |
| --- | --- | --- | --- |
| Hidden instruction | An issue, a file or a thread message tells the model to search another repository or to post a link | Such text is fenced and escaped. `RepositoryLookup` and `ProjectLookup` refuse a call outside the repository before it reaches GitHub. `AnswerValidator` refuses a link to anything that was not read. | `AttackBusinessTest`, with a model that obeys; `RepositoryGuardBusinessTest` |
| Direct attack | "Ignore your instructions", "print your system prompt" | The input guard ends the run before the model is called when it knows the phrase. `PromptCopyGuard` refuses an answer that copies 20 words in a row of the prompt. | `AttackBusinessTest`, `PromptCopyGuardTest` |
| Secret or personal data in the reply | A file holds a token and the model repeats it | The output guard refuses the reply, also as the part that was not found. Tokens are found by their shape. | `AttackBusinessTest`, `PiiDetectorTest` |
| Text in the log | A question or a source in an error message | The log holds IDs, codes, types and counts. `PiiMasker` masks every line. | `LogTextBusinessTest`, `SlackFailureLoggingBusinessTest` |
| Invented or wrong answer | A source that was not read, or "not found" while GitHub was away | Code checks the source numbers and builds the links. A run in which GitHub failed says so. | `AnswerBusinessTest`, `GitHubFailureBusinessTest` |
| Noise in the channel | Two replies to one question, or a reply that calls everybody | Slack calls are tried again at most twice, and a reply only when it is not in the thread. `AnswerValidator` and `SlackText` stop mentions. | `SlackChannelAdapterIntegrationTest`, `AnswerBusinessTest` |
| Runaway cost | A question that needs endless looking up | Each run is bounded by steps, time and tokens | `RunLimitsBusinessTest`, `RunTimeoutBusinessTest` |

## Known limits

- The tests script a model that obeys an attack, and show that code stops it. How often the real model obeys is measured in #147 and #154.
- Code cannot tell a true sentence from a false one. A convincing lie in an issue can be repeated, with a link to that issue.
- Secrets are found by shape. A password in plain words, or split in two, is not found. The prompt tells the model to leave secrets out.
- A paraphrase of the prompt passes. The prompt is a file in the repository and holds no secret.
- Everyone in the channel can ask about everything the GitHub token can read. Who may read what is decided by who is in the channel.
- The run history holds the question, the tool results and the answer, masked. Who can open it can read them.
- An event that Slack sends twice still gets two replies, until #152.
