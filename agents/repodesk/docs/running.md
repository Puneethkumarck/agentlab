# Running the agent

What the [team Slack agent](../README.md) keeps in its database, its settings, its daily cap, and how to watch it.

## What it records

The table `repodesk.delivery` in Postgres has a row for each message event: the IDs of the channel, the message and its thread, whether it was a mention, a status, the ID of the reply, the run's ID and times. It never holds text ([ADR-0002](adr/0002-slack-deliveries-in-a-postgres-table.md)). Rows are not deleted.

| Status | Meaning |
| --- | --- |
| `RECEIVED` | Saved, and not yet screened or answered |
| `IGNORED` | Not for the agent, by code or by the screening, or deleted since, or Slack refused the 👀 |
| `OFFERED` | The agent added 👀 and waits for someone to do the same |
| `WORKING` | The answer is being looked up |
| `ANSWERED` | The reply is posted, also one that says it found nothing |
| `FAILED` | The work ended in a failure; the thread may have a reply that says so |

When the agent starts, `PickUpHandler` takes what is still `RECEIVED` or `WORKING`, once Slack is connected. It first looks in the thread for a reply of its own that no row holds: then the agent stopped between posting and saving, and nothing is posted again. Otherwise the question starts over, with its text read from Slack, and its first attempt is paid for twice.

Three smaller tables: `spending` has the dollars of each UTC day, `cap_notice` the channels that were told about the cap, and `feedback` one row for each thumb, with the Slack ID of the person who added it.

- **Run one agent per database.** Two at once would pick up each other's work.
- **Two questions in one thread**, both in progress at a crash right after one reply: the older one counts as answered, which may be the wrong one.
- **A new question in the same thread**, answered in the moment the agent looks there after a start: its reply can count for the unfinished question.
- **When Postgres goes away during the work**, the reply is posted all the same. The next start finds it in the thread. A message the agent had decided to ignore is screened again then, however old it is.
- **When Slack does not show the message or its thread** at a pick-up, nothing is posted and the next start tries again.

| Setting | Default | Effect |
| --- | --- | --- |
| `repodesk.repository` | `REPODESK_REPOSITORY`, or AgentLab | The one repository it reads, on `main` |
| `repodesk.old-plans` | `openspec/changes/archive` | Files below this folder are old plans |
| `repodesk.run.max-steps`, `.token-budget`, `.timeout` | `16`, `800000`, `120s` | The limits of one run |
| `repodesk.thread.max-chars` | `6000` | The size of the earlier messages sent with a question asked in a thread; at least `1000` |
| `repodesk.screening.model` | `jev-1.16.0` | The decision model that screens, pinned to a version |
| `repodesk.screening.input-price` | `0.042` | Its list price in USD per million input tokens; output is free |
| `repodesk.offer.lifetime` | `24h` | How long an offer can be accepted |
| `repodesk.spending.daily-cap` | `20` | The most it may spend in one UTC day, in USD; more than `0` |
| `repodesk.feedback.grafana-url` | `http://localhost:3000` | The Grafana the list of 👎 answers links to |
| `DATABASE_HOST`, `DATABASE_PORT`, `DATABASE_NAME`, `DATABASE_USERNAME`, `DATABASE_PASSWORD`, `DATABASE_POOL_SIZE` | `localhost`, `5432`, `agentlab`, `agentlab`, `agentlab`, `5` | Its Postgres; Flyway creates the schema `repodesk` in it |
| `repodesk.evals.workflow`, `.job` | `eval.yml`, `eval scores` | The job whose log ends with the latest eval's scores |
| `repodesk.tools.result-max-chars` | `10000` | The size of one tool result |
| `repodesk.tools.search-page-size` | `10` | Files in one page of search results |
| `repodesk.tools.list-page-size`, `.comment-page-size` | `20`, `5` | Issues, pull requests, runs, jobs or files in one page; comments or reviews in one page |
| `repodesk.tools.log-lines` | `500` | Lines read from the end of a job's log |
| `application.clients.github.connect-timeout`, `.read-timeout` | `2s`, `10s` | The waits for GitHub's MCP server |
| `application.clients.typesafe.connect-timeout`, `.read-timeout` | `1s`, `3s` | The waits for TypeSafe |
| `application.clients.typesafe.max-retries`, `.retry-delay`, `.retry-timeout` | `2`, `200ms`, `5s` | More tries after a passing failure, the first wait, and the time after which no try starts |
| `application.slack.connect-timeout` | `2s` | The wait for a connection to Slack's Web API |
| `application.slack.read-timeout` | `5s` | The wait for an answer from it |
| `application.slack.open-timeout` | `10s` | How long a new socket may take until Slack's `hello` |
| `application.slack.check-interval` | `5s` | How often the connection is checked |
| `application.slack.retry-delay` | `10s` | The wait after a failed attempt to connect |
| `application.slack.call-retry-delay` | `1s` | The wait before a failed call is tried again; it doubles, and Slack's `Retry-After` wins |
| `application.slack.call-retry-max-wait` | `30s` | When Slack asks for a longer wait, the call fails at once |

## Daily cap

The agent adds up what its screenings and answers cost, per UTC day, and stops at `repodesk.spending.daily-cap` ($20). It counts each call as it ends, from its tokens and the prices in `application.yml`.

- **The first mention in a channel after that gets one notice** in its thread: nothing more until 00:00 UTC. Later ones that day get nothing, not even ⏳.
- **A message without a mention gets nothing** and is not screened. If screening that message was what reached the cap, and it was a question, its writer gets the notice.
- **An answer being written is finished**, so the day can end a little over the cap: by what the runs in progress still cost.
- **A question picked up after a restart is under the cap**, because it is paid for again. So a question that stops the agent each time cannot run up a bill.
- **A message without a mention that was being answered at a stop gets nothing** when it is picked up under the cap, and its ⏳ goes.
- **👀 on an offer does nothing** that day. The offer stays open for the rest of its 24 hours.
- **Nothing is made up for the next day.** Whoever asked has to ask again.
- **The sum is ours, not the bill.** A call that failed or was cut off is not counted. TypeSafe charges half its list price until 2026-12-31, and we count the list price. While Postgres is away, the agent keeps its spending in memory; a stop before Postgres is back loses that part. When it goes away just after a start, before the day's total was read once, a question is answered as if nothing was spent yet. A mention held back while it is away gets no notice, and the next start takes it up again.

To let it go on today, raise the setting and restart it. The evals set a cap of their own.

## Feedback

Anyone can add 👍 or 👎 to an answer, in any skin tone, and take it away again. The agent saves it beside the answer's run and changes nothing in the channel. Two 👍 of one person in two skin tones count as one, and removing either removes it. A thumb on another message, or on a reply without a run (a notice, or one found in the thread after a crash), is not saved. The gauge `agentlab.feedback`, tagged `thumb` with `up` or `down`, shows how many there are now.

```sh
make disliked
```

This lists the answers with a 👎, newest first: when, how many, a link to the thread and a link to the trace. The owner decides which become eval cases. It asks the running agent (`/actuator/disliked`), at `http://localhost:8082`, the port of the compose service, or at `REPODESK_URL` (`http://localhost:8080` for `bootRun`). Grafana in the local stack keeps traces for a limited time, and after that the second link finds nothing.

`bootRun` listens on every network interface, so others on your network can open the list too. The compose service listens on this machine only.

## How it does

The dashboard at `http://localhost:3000/d/agentlab-agents` shows its runs, cost, speed, alerts and the latest traces ([how to read it](../../research/README.md#the-dashboard)). These metrics are its own, and none holds text or an ID:

| Metric | Shows |
| --- | --- |
| `agentlab.spending.today`, `.cap` | US dollars spent this UTC day, and the daily cap |
| `agentlab.slack.connected` | 1 while the last check found Slack connected; missing without tokens |
| `agentlab.answer.wait` | From the message to the posted answer, without accepted offers |
| `agentlab.deliveries.unfinished` | Messages received or being worked on |
| `agentlab.pictures` | Pictures by `result`: `posted` or `failed` |
| `agentlab.screening` | Screenings by decision, and their time |
| `agentlab.feedback` | 👍 and 👎 there are now |
