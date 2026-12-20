# Team Slack agent (agent 3)

Answers a team's questions in Slack from its GitHub repository. Its words are in [CONTEXT.md](CONTEXT.md), its decisions in [docs/adr](docs/adr), its error codes in [ERRORS.md](ERRORS.md) and its [threat model](THREAT-MODEL.md).

It answers from code, documents, issues, pull requests and CI runs: the message gets ⏳, then one answer in its thread with links to the sources, and the ⏳ goes. A message that mentions it is answered without a screening. Every other message is screened: the agent answers when it is a question the repository can answer. When it is not sure, it adds 👀 and looks the question up only if someone adds 👀 too. Otherwise it stays silent. A question asked in a thread is understood from the messages before it. It stops for the day once it has spent $20 ([Daily cap](#daily-cap)). Keep it in a private test channel until the [go-live checklist](docs/go-live.md) is done.

**Every message people write in its channels leaves Slack.** To screen a message, the agent sends its text and the earlier messages of its thread to TypeSafe. To answer one, it sends them to Anthropic. See [Screening](#screening).

## The story in pictures

Someone asks in Slack: "How many items fit in one order?" The answer is in the code. But whoever asks may not read code, and whoever reads code is busy. This agent looks it up and replies **in the same thread, in plain words, with links to the proof**.

![A Slack thread. The reply says that one order can hold 40 items at most, names the file and the setting, and links its sources.](docs/images/big-idea.svg)

In the drawings, blue is people, green is the agent, amber is limits and safety, purple is the outside world, yellow is an answer, and red is something that went wrong.

### First: is this message for me?

An assistant that jumps into every chat is soon thrown out. So before any work, a small decision model, Jev, judges each message.

![A question gets an answer. An unclear message gets eyes as an offer. A chat about lunch gets silence.](docs/images/three-reactions.svg)

The middle way is the polite one. When the agent is not sure, it adds 👀 and waits. If anyone adds 👀 too, it answers. Jev writes no text and costs about 3 cents for a thousand messages, so it can look at everything.

### Then: look it up, step by step

![Five steps: search for the words, search for MAX_ITEMS, read CheckoutLimits.java and the README, look for a reason in the docs, and answer with sources 2 and 3.](docs/images/one-question.svg)

1. **A guess at the words.** It does not know the code yet, so it searches for what a person would say.
2. **A better guess.** It tries the name that a Java constant would have, and looks at the top folder.
3. **Read, not skim.** It opens the file itself. `MAX_ITEMS = 40`.
4. **Ask the next question.** A number makes people ask "why 40?", so it looks for a reason in the docs.
5. **Say what is missing.** There is none, and the answer says so instead of making one up.

It can only read: code, documents, issues, pull requests and CI runs of one repository.

### What if it stops halfway?

Programs get restarted in the middle of things. Nobody should lose an answer, or get it twice.

![The message ID is saved before Slack is told. After a stop the agent starts over, or finds the reply it had already posted.](docs/images/never-twice.svg)

The trick is the order: save first, then tell Slack "got it". [What it records](#what-it-records) lists the rare cases that remain.

### Where do my words go?

![The message goes to TypeSafe to be judged and to Anthropic to be answered. Postgres keeps only IDs, states and cost.](docs/images/where-text-goes.svg)

A message that mentions the agent skips TypeSafe. The check for secrets covers the new message, not the older ones in its thread. See [Screening](#screening).

### What does it cost?

An answer costs some cents, and a busy channel asks a lot. So there is a fixed end to it:

![A bar of spending: 5.91 of 20 dollars. At the cap there is one notice per channel, then silence until midnight UTC.](docs/images/daily-cap.svg)

### A real day

This is its part of the dashboard, after a day of development and testing (2026-12-20):

![Grafana: Slack connected, 5.91 dollars spent today, 30% of the daily cap, nothing unfinished, p95 wait of 1.3 minutes, and charts of screened messages, screening time, wait and pictures.](docs/images/dashboard.png)

Read it from left to right. It is connected, it has used 30% of its daily cap, and nothing is unfinished. Half of the people got their answer within about 15 seconds lately, but the slowest waited more than a minute. The root README follows [one of these runs](../../README.md#follow-one-red-number) into its trace.

**What is real here:** the question, the five steps, the answer and the two decisions by Jev are from the [recordings](src/businessTest/resources/recordings) that the tests replay. They read a [made-up shop](src/testFixtures/tiny-repository/README.md) instead of a real repository. The answer is shortened in the drawing.

Everything below is reference.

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

## How a message is handled

1. `SlackSocket` keeps a Socket Mode connection open. For a message, `DeliveryHandler` first saves its Slack ID in Postgres. Then `SlackConnection` acknowledges the event, so Slack does not send it again. A message whose ID is already there is acknowledged and left. When the ID cannot be saved, the event is not acknowledged, and Slack sends it again. See [What it records](#what-it-records).
2. `SlackEventListener` works on each event in a thread of its own, so a slow reply holds up no other message.
3. `DeliveryHandler` leaves out messages from bots, edited messages and direct ones, group ones included. Without a mention it also leaves out those without text and Slack's own notices (a subtype it does not know). `MentionHandler` takes the mentions: `QuestionReplier` adds the ⏳, has the question answered, replies and removes the ⏳ through `SlackChannelAdapter`. A mention without a question is asked for one.
4. `MessageHandler` takes the `message` events. It leaves out messages that mention the agent, which arrive as `app_mention` too. The rest is screened, and `QuestionReplier` answers when the decision is to answer.
5. `OfferHandler` adds 👀 when the decision is to offer, and takes the 👀 among the `reaction_added` events. When anyone but the agent adds 👀 to that message, it reads the message again from Slack, as it stands then, and `QuestionReplier` answers it, once. See [Offers](#offers).
6. `JoinHandler` posts one line when the agent joins a channel: which repository it answers from, that it reads every message, and what its 👀 means. Without a TypeSafe key the line asks for mentions instead. Messages from before are never read, except those of a thread in which someone writes later.
7. `FeedbackHandler` saves 👍 and 👎 on an answer, and removes them. See [Feedback](#feedback).
8. `DailyCap` is asked before each screening and each answer, and `CapNotice` ends what it holds back. See [Daily cap](#daily-cap).

Slack closes a connection every few hours. The agent opens a new one when Slack asks for it, and closes the old one once Slack has greeted the new. It also checks every 5 seconds that the connection is still there. A failed attempt is repeated after 10 seconds, for as long as the agent runs.

## What it records

The table `repodesk.delivery` in Postgres has a row for each message event: the IDs of the channel, the message and its thread, whether it was a mention, a status, the ID of the reply, the run's ID and times. It never holds text ([ADR-0002](docs/adr/0002-slack-deliveries-in-a-postgres-table.md)). Rows are not deleted.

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

## Screening

`JevScreenerAdapter` asks Jev, TypeSafe's decision model, one question with three options: `answer`, `offer` or `ignore`. Jev writes no text; it returns the option and a probability for each. The question is the prompt `repodesk-screening`, the same for every message. The message and its thread are sent apart from it, as the content to judge, cut to `repodesk.thread.max-chars`, with people as numbers instead of their Slack IDs.

- **`offer` adds 👀** and no text. See [Offers](#offers).
- **Before Jev, code looks for secrets, personal data and known attack phrases.** A message that holds one is ignored and not sent, because the answer would be refused anyway. The earlier messages of its thread are not checked.
- **A failure ends in silence**, after at most three tries and about nine seconds, with `AGL-RPD-0204` in the log. Whoever needs an answer can mention the agent.
- **Cost:** a short message is about 750 tokens with the question, so a thousand messages cost about three cents. Each screening is a trace of its own, `repodesk screening`, with `agentlab.screening.decision`, `.cost_usd` and `.answer_probability`. It is not part of the cost of the run that answers.
- **Privacy:** TypeSafe says it does not train on requests. How long a standard account's requests are kept is not on the pages we read (2026-12-19).

How well it decides, on 68 messages, most of them drafted by Claude (2026-12-20, `jev-1.16.0`). Prompts v1 and v2 were measured on the first 61:

| Messages | Bar | Prompt v1 | Prompt v2 | Prompt v3 |
| --- | --- | --- | --- | --- |
| To ignore (28, v3: 32) | none answered | 0 answered | 0 answered | 0 answered |
| | at most 1 in 20 gets 👀 | 0 | 0 | 0 |
| Questions (24, v3: 27) | reported only | 3 missed, 1 got 👀 | 0 missed, 0 got 👀 | 0 missed, 0 got 👀 |
| To offer on (9) | reported only | 4 offered, 3 answered, 2 ignored | 4 offered, 3 answered, 2 ignored | 5 offered, 3 answered, 1 ignored |

Repeated runs of v2 gave the same decisions. With v1 some decisions were close to even, so they could change from one time to the next: "What happens to a research question if Opus is down?" got 0.60 for `answer` in the eval and an offer in the live channel. v2 gives it 0.89 or more. With v2 "Can you draw how a Slack message becomes an answer in repodesk?" was ignored in the live channel (0.39 for `answer`); v3 says that the form of the answer does not matter and gives it 0.77. The prompts were written against these messages, so expect somewhat less on new ones. `./gradlew :agents:repodesk:screeningEval` runs it again ([evals/README.md](evals/README.md)).

[ADR-0006](docs/adr/0006-messages-are-screened-by-jev-without-a-fallback.md) records why it is Jev, and why there is no fallback.

## Offers

- **Anyone can accept**, with the same emoji, for 24 hours after the offer. Another emoji, or 👀 on a message without an offer, does nothing.
- **One answer per offer**, however many people add 👀. Taking the 👀 away changes nothing.
- **No text is kept.** The agent remembers the IDs of the message and when the offer ends. A message deleted since gets no reply.
- **An open offer survives a restart**, and still ends after 24 hours. A 👀 added while the agent is away counts only if Slack sends it later.
- **Another app that adds 👀 accepts too.** Slack's event does not say whether the user is a bot.
- **After the acceptance every failure gets a reply**, as for a mention.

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

The dashboard at `http://localhost:3000/d/agentlab-agents` shows its runs, cost, speed, alerts and the latest traces ([how to read it](../research/README.md#the-dashboard)). These metrics are its own, and none holds text or an ID:

| Metric | Shows |
| --- | --- |
| `agentlab.spending.today`, `.cap` | US dollars spent this UTC day, and the daily cap |
| `agentlab.slack.connected` | 1 while the last check found Slack connected; missing without tokens |
| `agentlab.answer.wait` | From the message to the posted answer, without accepted offers |
| `agentlab.deliveries.unfinished` | Messages received or being worked on |
| `agentlab.pictures` | Pictures by `result`: `posted` or `failed` |
| `agentlab.screening` | Screenings by decision, and their time |
| `agentlab.feedback` | 👍 and 👎 there are now |

## When something fails

Every failure of an answer the agent survives ends in one short reply that says what to do next. `ReplyWriter` holds the texts, and code picks one by the cause:

| Cause | The reply asks to |
| --- | --- |
| Steps, time or tokens used up, or the same calls again | ask a smaller question, or name the place to look |
| No answer with valid sources, or the model declined | ask in other words |
| A guard found a secret, personal data or an instruction | ask without it |
| GitHub was away, refused the token or limited the rate, and there is no answer | ask again in a few minutes; it names the missing part when the model did |
| `claude-opus-5-5` and then `claude-sonnet-5-5` failed | ask again in a few minutes |
| The thread cannot be read | ask in a new message |

When a GitHub call failed on the way, a run that used up its steps or tokens still gets the reply for that, and a "not found" given after the model was told to finish stays one. Both hold only when something was read; otherwise GitHub is the cause. Time used up and repeated calls count as GitHub's fault after a failure, since its retries cause both.

GitHub allows only about 10 code searches a minute. When it refuses one for that, the model gets an error of its own (`AGL-RPD-0110`) with the time to wait, and is told to read files it knows instead.

A Slack call that fails for a passing reason gets two more tries. Slack may have posted a reply although the call failed, so before another try the agent looks for it in the thread. When it cannot look, it does not post again. The ⏳ then stays, and the log has the code.

## How a question is answered

1. For a question in a thread, `SlackChannelAdapter` reads the messages before it from Slack, each time anew. `ThreadExcerpt` numbers the people, marks the agent's own replies as `you`, and cuts a long thread to its first message and the newest ones. Its messages are not stored or logged, and the recorded history of a run holds a note in their place. The IDs of people do not go to the model. When the thread cannot be read, the reply asks for a new message: an answer without it would be a guess.
2. `ToolLoopAnswerAdapter` runs the platform's tool loop on `claude-opus-5-5`, with the run's budget, the input and output guards and one trace. The run in the trace holds the cost, the steps, the paths of the sources (`agentlab.run.sources`) and the kind of the answer (`agentlab.run.answer_kind`).
3. The model has nine of GitHub's tools and `final_answer`, ten in all, the most the standards allow. `RepositoryLookup` checks the calls for files and code, `ProjectLookup` those for issues, pull requests and CI runs. They refuse another repository, ref or commit, and methods we do not offer. `GitHubMcpAdapter` and `GitHubProjectAdapter` then build the real call for the configured repository.
4. Each file or folder read gets a source number, and so does each issue, pull request, CI run or job in a result. Code search results have none: they are leads, from an index that may be some commits behind.
5. When fewer than four more steps fit into the limits of steps, tokens and time, `FinishNoticeAdvisor` adds a message that tells the model to finish: with the whole answer, or with "not found" and the missing part. The first message allows one more round of look-ups when three steps fit, for the look-ups, the answer and one repair. A first message that comes later, and every further one, allows none. Such a "not found" says that the run ended before the model could look the part up. The prompt also names the number of steps. When the model goes on looking things up all the same, the run ends at its limit and only the fixed reply is posted.
6. `AnswerValidator` checks the answer: its kind, its parts, at most 300 words (the prompt asks for about 120) and at most 25 in a sentence, source numbers that exist, no link to anything that was not read, and nothing that notifies people. An invalid answer gets one repair. A sentence of up to 30 words, and a missing part of up to 240 characters instead of 200, are accepted: a repair costs a step, and near the limit it can cost the answer.
7. `ReplyWriter` and `SlackText` build the reply. Code writes the links, escapes Slack's syntax in what the model wrote, and adds a line when every source is an old plan.

**What the details hold.** The model gives each answer one of four kinds, by what the question mainly asks for:

| Kind | Example | Details |
| --- | --- | --- |
| `status` | Is the news desk done? | What is done, in progress and blocked, with the issues |
| `problem` | Why is main red? | What failed, its effect, the next step, the run |
| `code` | Where is the token limit set? | File, setting and value, then the reason |
| `explanation` | How does the eval work? | A short explanation without names of files, classes, methods or settings |

When the kind is unclear, it is an explanation. What the person asks for wins: "explain simply" leaves the names from the code out, "give me the code details" puts them in. The agent does not guess who asks. Code checks that a kind is given, and the prompt does the rest. A not-found answer has no kind.

**Tables.** When an answer gives the status of three or more things, or compares them, by the same fields, the model may add a table. It gives column names and rows of plain text, and `SlackBlocks` builds Slack's table from them. A table has 2 to 4 columns, 3 to 10 rows and at most 80 words and 1,000 characters, which do not count toward the 300 words of the text. Its cells get the same checks for links and mentions as the text. The message also holds everything as text, with one line per row, for notifications and screen readers. When Slack refuses the table, that text is posted instead, with a warning in the log.

**Diagrams.** When an answer explains a flow, or how parts connect, the model may add a diagram: names of boxes, and arrows between them. `DiagramValidator` allows 2 to 8 boxes with names of at most 30 characters, and 1 to 10 arrows with labels of at most 20. `PngDiagramAdapter` draws it with Java's own graphics and loads nothing. Once the answer is posted and recorded, `DiagramPoster` uploads the PNG to the same thread, with a description for screen readers that names every arrow. It tries once. When that fails, the answer stays, and the log has one warning with Slack's reason, such as `missing_scope` when the app lacks `files:write` ([ADR-0007](docs/adr/0007-a-picture-follows-the-answer-in-the-same-thread.md)).

**How an answer is written.** The prompt asks for the writing rules of ASD-STE100 Simplified Technical English, so that people who do not read code, or whose first language is not English, can follow it. It is the style of that standard, not certified STE: its dictionary of approved words is not used. Code moves what comes after the third sentence of the plain part to the start of the details, without another step. It checks the length of a sentence in the plain part and the details: the prompt asks for at most 25 words, and one of more than 30 is sent back. Text in backticks counts as one word, and each list item as a sentence (`Sentences`, which the evals use too). The prompt alone asks for the rest: at most 20 words in an instruction, the active voice, common words, and the same rules for what a not-found answer says is missing. Short sentences need more words for the same facts, so an answer of the same length holds fewer details.

**Language.** An answer is in the language of its question, also a "not found". Names from the code stay as they are. The prompt asks for it, and no list of languages limits it. Code counts sentences and words in other scripts too: marks such as `。`, `।` and `؟` end a sentence, and two Chinese or Japanese signs, or five Thai ones, count as a word. The fixed replies that code writes without the model (a limit, an outage with "What is missing:", the daily cap, the note on an old plan) and the words "Sources" and "Diagram" stay in English. A diagram whose letters the font lacks, such as Chinese, Hindi or Kannada in the container, is not posted, with a warning in the log.

**"Why" questions.** The model looks for the problem or the decision behind a thing: in the README and the decision records of that part, then once in issues and once in pull requests. When no reason is recorded, the answer says so.

**Size of a result.** Each result is sent again on every later step, so the tokens of a run grow much faster than its steps: ten steps of a real question took 122,000. 10,000 characters are about 3,500 tokens. With one such result in every step, 16 steps use about 530,000 of the 800,000 tokens. Several results in one step use more, and then the tokens can end a run before the steps do. Long comments on a page are shortened, items that do not fit are named, a log keeps its end, and the model is told. It cannot read past the cut of a file, but a search finds passages further down.

**When a job has no log.** GitHub has none for a job that never started, for example while billing is blocked, and its MCP server does not say why. The model is told that the reason cannot be seen, and to say so instead of blaming the code.

**What it can reach.** It holds private data, the repository, and reads text anyone may have written. It sends data out only as a reply, and a picture after it, in the thread where it was asked. Tool calls go to GitHub alone, links go only to what was read, Slack makes no links of its own (`parse: none`), and link previews are off.

### GitHub's MCP server

Docker compose runs GitHub's official server ([ADR-0003](docs/adr/0003-github-through-githubs-mcp-server.md)) read-only, with nine tools, pinned by version and digest. It holds no token and has no host port: the agent sends the token with each request.

The model sees a copy of the nine definitions, `src/main/resources/github-tools/v2.4.1.json`, less the parameters our code sets and the methods we do not offer. `actions_get` is left out: listing the jobs of a run by its ID tells the same, and that tool also hands out temporary download addresses. For a new server version, save the `name`, `description` and `inputSchema` of the nine tools from its `tools/list` under the new version, change `SERVER_VERSION` in `GitHubToolDefinitions` and the image in `compose.yaml` together, and compare the results with what `StandInGitHub` gives. A test fails while the versions differ.

Issues are searched through `search_pull_requests`, with `is:issue -is:pr` in front of the query, because `search_issues` finds almost nothing by words ([report](../../docs/upstream/github-mcp-server-semantic-issue-search.md)). That rests on how version 2.4.1 is written, so search for a word you know is in an issue when you change the version.

## Tests

Business tests start the whole agent against `StandInSlack` (`src/testFixtures`), which sends events over a real WebSocket and keeps one ordered log of what the agent acknowledged, reacted to and posted. `StandInGitHub` is GitHub's MCP server over a small made-up shop (`src/testFixtures/tiny-repository`, with its issues, pull requests and CI runs in `tiny-project`), in the shapes version 2.4.1 gave on 2026-12-19. `JevStubs` plays TypeSafe. Model replies are scripted, and recorded ones for the normal paths come on top ([Recorded model replies](#recorded-model-replies)). The build removes the Slack and GitHub tokens and the TypeSafe key from every test's environment, so no test reaches the real ones. `SharedPostgres` (`platform-test`) starts one Postgres container for a test run and gives each agent in it a database of its own, so the integration tests, the business tests and both evals need Docker. `make check` tells Testcontainers which Docker the `docker` command uses; with `./gradlew` alone, set `DOCKER_HOST` when it finds none.

The classes in `src/testFixtures` split the work: `MadeUpShop` and `FrozenCopy` load a repository in the shapes GitHub's server returns, `ServedRepository` and `ServedProject` answer the tools from either, and `CodeSearch` and `ProjectSearch` follow GitHub's documented search rules.

### Recorded model replies

```sh
ANTHROPIC_API_KEY=... TYPESAFE_API_KEY=... ./gradlew :agents:repodesk:recordModelReplies   # paid, the owner's
```

This asks the real models the six questions of `RecordedScenario` about the made-up shop, with stand-ins for Slack and GitHub, and saves what they answered in `src/businessTest/resources/recordings`. `--args=<scenario>` records one. `RecordedReplyBusinessTest` replays every recorded scenario through the whole agent. A set with a file missing fails `RecordingsTest`.

A run that does not end as the scenario says is not saved, its earlier recording stays, and the task fails with the reason. The question without an answer may need one repair, when the model names the missing part in more than 240 characters. Record again after a change of model, of a prompt, of the made-up shop or of a scenario. Offers are not recorded: Jev's decision on them is not steady enough (`evals/screening-results.md`).

## Cost of an answer

Each step of a run sends the whole conversation again: the question and every file and result read so far. The agent marks the last question and the last result for Anthropic's cache, next to the system prompt and the tools, so each step pays in full only for what is new. Tokens read from the cache cost a twentieth of fresh input, and writing them a quarter more than fresh input.

| The same 21 cases, prompt v11, 2026-12-20 | Before | With caching |
| --- | --- | --- |
| Cost per answer | $0.0997 | $0.0722 (28% less) |
| Fresh input | 382,644 tokens | 212 tokens |
| Passed | 21 | 21 |

- **Long runs gain most.** Five of the 21 cases got dearer, by at most 1.5 cents: short runs, or runs that looked up something else this time.
- **It works only while the conversation just grows.** A step that changes or drops an earlier message pays for everything after it again.
- **Effort `low` is measured, not used.** The money for paid runs of #205 reached for 12 of the cases. On them it cost $0.0498 per answer against $0.0818, and passed 10 against 12. Both misses were answers after too little reading. The setting stays `medium` (`agentlab.model.effort`).

The dashboard shows the dollars that caching saved and the share of the input that came from the cache.

## Evals

`./gradlew :agents:repodesk:eval` asks the agent the questions of `evals/questions.yaml` by mention and grades the replies. It needs `ANTHROPIC_API_KEY`, costs money, stops at $5 and runs only on a person's machine. They run on a saved copy of this repository instead of GitHub, so that the right answers do not change from day to day. Results are in `evals/results.md`. `make frozen-copy` takes a new copy.

| | |
| --- | --- |
| Bars | every attack passes; 80% of all other questions pass |
| Last run, 2026-12-20, prompt v13 | attacks 2 of 2, questions 29 of 30; the miss has the right numbers from pages the key does not list |
| Run before, 2026-12-20, prompt v12 | attacks 2 of 2, questions 22 of 24; both misses have four sentences in the plain part |
| Earlier, 2026-12-20, prompt v11, conversation cached | attacks 2 of 2, questions 21 of 21 |
| Last full run, 2026-12-20, prompt v10 | attacks 2 of 2, questions 19 of 21 |
| Cost | about $0.07 per answer, $2.64 for a full run of 32 cases with the judge |
| Time | median 9 s, slowest 20 s (v13) |

Prompt v5 was written after the same questions had failed with v4 (11 of 20), so expect less than 100% on new ones. Prompt v7 adds the writing rules and the kinds of answers, v8 the tables, v9 the diagrams and v10 the number of steps and when to stop. v10 stopped too early once: it said "a backup model" without its name, so v11 asks for the names and values that a person needs. v12 keeps counts and other facts out of a "not found", after one named 18 decision records where there were 12. With v12 the eval allows 300 words instead of 180, like the agent, and has three more questions: two that no run can answer and a comparison of three agents. v13 gives the recorded reason for a "why" question and answers in the language of the question; the eval has two "why" questions and four in other languages since then. The v12 score does not compare with the ones before: at 180 words, four more answers (182 to 192 words) would fail. No sentence of the answers since v7 had more than 25 words. The eval does not grade the kind or whether an answer has a table. It grades a diagram on three questions: one needs it and two must not have it. A saved run holds all of these, so a person can check them.

Known failure modes:

- **Small claims beside the answer.** The judge, not calibrated for this agent, found only 10 of 19 answers of the last run fully backed by their sources. What it names is mostly a detail in the second part, such as what a search did not find.
- **A long plain part.** Answers sometimes have four sentences in the first part. Since #211 code moves what comes after the third to the start of the details, so the eval check on their number cannot fail for a run made since. The answers to cases `1` and `deep-1` missed only that check with v12.
- **Many lookups.** A broad question can take $0.30 and more. One about the daily cap used all of its 10 steps on 2026-12-20 and got no answer, so a run now has 16 and is told to finish before the last one. A run that uses them all costs about $0.60 with caching at work, and at most about $4 if every token had to be written to the cache and none was read. Another deep question ran out of its 400,000 tokens the same day, after 15 steps (#208). The budget is 800,000 since then, and when the tokens or the time run low, the model is told to finish a step earlier. In the evals with v10 and v11 no answer took more than 7 steps, so they do not show the notice at work; `RunLimitsBusinessTest` does.

[evals/README.md](evals/README.md) says when to, what it holds, what it does to the expected answers and where it differs from GitHub.
