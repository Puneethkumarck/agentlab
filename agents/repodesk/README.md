# Team Slack agent (agent 3)

Answers a team's questions in Slack from its GitHub repository. Its words are in [CONTEXT.md](CONTEXT.md), its decisions in [docs/adr](docs/adr), its error codes in [ERRORS.md](ERRORS.md) and its [threat model](THREAT-MODEL.md).

**Every message people write in its channels leaves Slack.** To screen a message, the agent sends its text and the earlier messages of its thread to TypeSafe. To answer one, it sends them to Anthropic. See [Screening](docs/messages.md#screening). Keep it in a private test channel until the [go-live checklist](docs/go-live.md) is done.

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

**Next:** [start it](#start-it), or read what it does with [messages](docs/messages.md#screening) and [money](docs/running.md#daily-cap). Everything below is reference.

## What it does

It answers from code, documents, issues, pull requests and CI runs: the message gets ⏳, then one answer in its thread with links to the sources, and the ⏳ goes. A message that mentions it is answered without a screening. Every other message is screened: the agent answers when it is a question the repository can answer. When it is not sure, it adds 👀 and looks the question up only if someone adds 👀 too. Otherwise it stays silent. A question asked in a thread is understood from the messages before it. It stops for the day once it has spent $20 ([Daily cap](docs/running.md#daily-cap)).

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
