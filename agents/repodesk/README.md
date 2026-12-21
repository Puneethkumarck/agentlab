# Team Slack agent (agent 3)

Answers a team's questions in Slack from its GitHub repository. Its words are in [CONTEXT.md](CONTEXT.md), its decisions in [docs/adr](docs/adr), its error codes in [ERRORS.md](ERRORS.md) and its [threat model](THREAT-MODEL.md).

**Assume that every message people write in its channels leaves Slack.** To screen a message, the agent sends its text and the earlier messages of its thread to TypeSafe. To answer one, it sends them to Anthropic. Code holds back a new message in which it finds a secret, personal data or a known attack phrase, but it does not check the earlier messages ([Screening](docs/messages.md#screening)).

It has been live since 2026-12-20. Start your own copy in a private test channel, and go through the [go-live checklist](docs/go-live.md) before you invite it anywhere else.

## The story in pictures

> **In one line:** ask in Slack, and get one answer in the thread, in plain words, with links to the proof.

### One question

![Six panels. Someone asks in Slack how many items fit in one order. The agent marks the message with an hourglass. It opens CheckoutLimits.java and finds MAX_ITEMS = 40. It looks for a reason and finds none. Code checks its sources. It replies once: 40 at most, no reason given, two links.](docs/images/one-question.svg)

### When it speaks, and when it does not

![Three panels. A question gets an answer. When the agent is not sure it adds eyes, and answers if you add eyes too. A message about lunch gets nothing.](docs/images/when-it-speaks.svg)

### The power goes out

![Three panels. The agent saves the ID of a message before it tells Slack "got it". Then it is stopped. After the restart it looks for its own reply: if it is there, done; if not, it starts over.](docs/images/it-forgets-nothing.svg)

### Where your words go

![Three panels. A password or an attack is stopped at the door. Other messages go to Jev at TypeSafe, and those it answers to Claude at Anthropic. The database keeps IDs and cost, not text.](docs/images/where-words-go.svg)

### The purse

![Three panels. Each answer costs some cents. At 20 dollars the agent says so once in a channel and stops. It sleeps until 00:00 UTC.](docs/images/the-purse.svg)

### A real day

![Grafana: Slack connected, 5.91 dollars spent today, 30% of the daily cap, nothing unfinished, p95 wait of 1.3 minutes, and charts of screened messages, screening time, wait and pictures.](docs/images/dashboard.png)

Its row on the dashboard, 2026-12-20. [Follow one run into its trace](../../README.md#follow-one-red-number).

<details>
<summary>What is real in these pictures</summary>

The question, the look-ups, the answer and the decision about lunch come from [recordings](src/businessTest/resources/recordings) that the tests replay, on a [made-up shop](src/testFixtures/tiny-repository/README.md). The answer is shortened. The ID 42 and the password are made up. A message that mentions the agent goes to Claude without Jev, and the check at the door covers the new message, not the older ones in its thread.

</details>

**Next:** [try it without keys](#try-it-without-keys), [start it](#start-it), or read [what building it taught us](#what-building-it-taught-us).

## What it does

It answers from code, documents, issues, pull requests and CI runs: the message gets ⏳, then one answer in its thread with links to the sources, and the ⏳ goes. A message that mentions it is answered without a screening. Every other message is screened: the agent answers when it is a question the repository can answer. When it is not sure, it adds 👀 and looks the question up only if someone adds 👀 too. Otherwise it stays silent. A question asked in a thread is understood from the messages before it. It stops for the day once it has spent $20 ([Daily cap](docs/running.md#daily-cap)).

## Try it without keys

You need JDK 25 and Docker. This costs nothing and reaches neither Slack nor GitHub:

```sh
./gradlew :agents:repodesk:businessTest --tests '*RecordedReplyBusinessTest'
```

It starts the whole agent and plays six short conversations with stand-ins for Slack and GitHub: a question about code, one about status, a follow-up, one without an answer, one without a mention, and chat to ignore. Each runs twice, with replies saved from the real models and with scripted ones, so the report in `agents/repodesk/build/reports/tests/businessTest/index.html` shows 12 tests. When the test finds no Docker, set `DOCKER_HOST` to the address `docker context inspect` shows.

## Start it

1. Create a Slack app with the settings below and invite it to a test channel (`/invite @<the app>`).
2. Make a fine-grained GitHub token for the one repository, with read access to its contents, issues, pull requests and actions, and nothing else.
3. Put the tokens in your shell. Keep them out of this repository; they are never logged.

   ```sh
   export SLACK_APP_TOKEN=...   # app-level token, starts with xapp-
   export SLACK_BOT_TOKEN=...   # bot token, starts with xoxb-
   export GITHUB_READ_TOKEN=... # the GitHub token
   export ANTHROPIC_API_KEY=... # every answer is a paid model run
   export TYPESAFE_API_KEY=...  # optional; without it only mentions are answered
   export REPODESK_REPOSITORY=owner/name   # optional; AgentLab itself by default
   ```

4. From the repository root, `docker compose up --build -d --wait` starts it beside the other agents, with GitHub's MCP server and Postgres. `./gradlew :agents:repodesk:bootRun` runs it alone and needs that server at `GITHUB_MCP_URL` (default `http://localhost:8090`) and a Postgres: `docker compose up -d --wait postgres` starts one where the agent looks for it.
5. Mention it in the channel, or just ask. `docker compose logs repodesk` shows `AGL-RPD-0200` when it cannot connect.

Without Postgres it does not start. With neither token it starts, reports healthy and stays disconnected, with one warning in the log. With only one it does not start. Without `TYPESAFE_API_KEY` it answers mentions only, with another warning.

The TypeSafe key comes from [console.typesafe.ai/keys](https://console.typesafe.ai/keys). Read their [legal page](https://docs.typesafe.ai/legal.md) before you use it in a channel where people talk about anything private.

### The Slack app

| Setting | Value |
| --- | --- |
| Socket Mode | on |
| App-level token scope | `connections:write` |
| Bot token scopes | `app_mentions:read`, `channels:history`, `groups:history`, `channels:read`, `groups:read`, `chat:write`, `files:write`, `reactions:read`, `reactions:write` |
| Bot events | `app_mention`, `message.channels`, `message.groups`, `reaction_added`, `reaction_removed`, `member_joined_channel` |

## What building it taught us

1. **Decide whether to speak before you decide what to say.** Most messages in a channel are not for the agent. A small decision model screens each one for less than a hundredth of a cent, and an answer costs about 7 cents. When it is unsure it offers with 👀 instead of guessing. [Screening](docs/messages.md#screening) · [ADR-0006](docs/adr/0006-messages-are-screened-by-jev-without-a-fallback.md)
2. **Save first, then say "got it".** Slack never repeats a message it knows was received, so one that is lost after that is gone. The agent saves the message's ID first, and after a restart looks for its own reply before it starts over. [ADR-0002](docs/adr/0002-slack-deliveries-in-a-postgres-table.md)
3. **The model writes, code checks.** The model names its sources by number, and code builds the links, so it cannot link to a page it did not read. An answer that breaks a rule gets one repair. That proves where an answer looked, not that every sentence is right. [How an answer is made](docs/answers.md)
4. **Tell the model to finish before the limit does.** A question about the daily cap used all of its 10 steps and got no answer. Now code asks for the answer while there is still room for one repair. [Known failure modes](docs/quality.md#evals)
5. **Cache the conversation.** Each step sends everything again. Caching cut the cost of an answer by 28% on the same 21 questions, and all of them still passed. [Cost of an answer](docs/quality.md#cost-of-an-answer)
6. **Measure a cheaper setting before you use it.** Effort `low` cost 39% less on 12 questions, but passed 10 of them where `medium` passed all 12. We kept `medium`. [Cost of an answer](docs/quality.md#cost-of-an-answer)

## Known limits

- **It can be wrong in the details.** In the last eval 29 of 30 questions passed, but a second model, not yet calibrated, found only 14 of 28 answers fully backed by their sources. Open the links.
- **Whoever is in the channel can ask about everything its GitHub token can read**, also people without access to the repository.
- **It only answers.** It reads one repository on `main`, writes nothing to GitHub, and takes no direct messages.
- **When TypeSafe is down, it answers mentions only**, and does not say so.

## Read more

| Page | What it answers |
| --- | --- |
| [How a Slack message is handled](docs/messages.md) | When does it answer, offer or stay silent? What does it say when something fails? |
| [How an answer is made](docs/answers.md) | Which GitHub tools does it have, and what may an answer hold? |
| [Running the agent](docs/running.md) | What does it store? Which settings, caps, thumbs and metrics are there? |
| [Tests, cost and evals](docs/quality.md) | How good is it, what does it cost, and where does it fail? |
| [Going live](docs/go-live.md) · [Evals](evals/README.md) | The checklist for a real channel, and how to run the evals |
| [Glossary](CONTEXT.md) · [Decisions](docs/adr) · [Threat model](THREAT-MODEL.md) · [Error codes](ERRORS.md) | Its words, why it is built this way, what can go wrong, and what `AGL-RPD` codes mean |
