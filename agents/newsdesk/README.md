# Stablecoin news desk (agent 2)

The news desk reads one day of news and turns what it holds about stablecoins, and about AI agents that handle money, into a short digest. Several publishers often report the same event. The news desk tells it once, in a few sentences, with links to everyone who reported it.

It is for anyone who wants to follow this field without reading every feed. It is also an experiment: the same digest is built in six different ways, to see which works best. They are: the **chain**, the default, works in three stages (select, group, write); the **route** gives each story to a writer for its category; the **parallel** variant takes three votes on every item before it groups and writes; the **orchestrator-workers** variant plans the stories in one call and has a worker write each one; the **evaluator-optimizer** has an editor score each draft and the writer rewrite it at most twice; and the **baseline** does it all in one model call.

**How you use it**

| You | The news desk |
| --- | --- |
| Ask for a day | Returns up to 10 stories, the most important first, each with a category, a summary and links |
| Ask for a day without news on the subject | Says that there is none |
| Ask for a day that was not fully captured | Names the feeds with a gap, or refuses when too much is missing |
| Send the same request again after a crash or a timeout | Goes on where it stopped |
| Send the same request again after an answer | Returns the stored digest, with no model call |
| Set up Slack | Sends each finished day to one news channel by itself, once |
| Type `/digest` in that news channel | Posts the newest digest there, or that of the date you add |

**What it does not do:** it collects no news itself. It reads a folder of feeds that were captured earlier, and only their titles and short teasers, not the full articles. It can be wrong, so follow the links when it matters. A digest of a sample day costs $0.02 to $0.04.

> **Before you use it:** the sample days in this repository are invented. The real news is kept in a separate private repository, because the text belongs to its publishers ([ADR-0001](docs/adr/0001-news-corpus-stays-out-of-the-public-repo.md)). The items of the day you ask for go to Anthropic. With Slack on, the summaries, the links and the names of the feeds go to Slack, and each finished day starts a paid run without being asked. The agent has no login, so keep its port on your own machine.

To run your own, [ask for a digest](#ask-for-a-digest) of a sample day. Its [words](CONTEXT.md), [error codes](ERRORS.md) and [threat model](THREAT-MODEL.md) have their own pages.

## The story in pictures

> **In one line:** a whole day of stablecoin news, each story told once, with links to everyone who reported it.

![A map of the agent. You ask for a day. The agent reads the captured feeds of that day and looks for gaps. Then it selects, groups and writes, within limits, and code checks each stage. The digest has stories, links and a word about gaps. Tests, evals, a dashboard and traces show whether to trust it. Outside are the publishers' feeds, Claude and Slack.](docs/images/map.svg)

In the drawings, blue is you, green the agent, purple everything outside, amber limits and checks, yellow data and answers, and red what is stopped or fails.

- [The basics](#the-basics)
- [1. One day of news](#1-one-day-of-news)
- [2. A hole in the day](#2-a-hole-in-the-day)
- [3. Is this about stablecoins?](#3-is-this-about-stablecoins)
- [4. Who said the same thing?](#4-who-said-the-same-thing)
- [5. One digest, six ways to build it](#5-one-digest-six-ways-to-build-it)
- [6. The model picks numbers, code adds the links](#6-the-model-picks-numbers-code-adds-the-links)
- [7. Pick up where it stopped](#7-pick-up-where-it-stopped)
- [8. News that gives orders](#8-news-that-gives-orders)
- [9. When it stops](#9-when-it-stops)
- [10. Into the Slack channel](#10-into-the-slack-channel)
- [11. How we know that it works](#11-how-we-know-that-it-works)
- [Where to look in the code](#where-to-look-in-the-code)
- [More words](#more-words)

### The basics

The agent's own words. The [glossary](CONTEXT.md) defines them exactly.

![The agent's own words: 1. A list of news that a publisher keeps up to date on the web. 2. One entry in a feed. The article behind the link is never read. 3. One copy of every feed, with its time. Captures are made outside the agent. 4. The items published on one day, each link once. 5. A stretch of the day that no capture of a feed covers. 6. News that belongs to one of three areas. 7. One event, however many publishers report it. 8. Where a story comes from: the items that report it, with their links. 9. The answer for one day. 10. Every story has one. It also has topics, from the three areas. 11. One way to build the digest from the same day. 12. The result of a finished stage, kept in case the run breaks off.](docs/images/basics.svg)

In the lists below, **in code** means that a rule holds whatever the model writes. **In the prompt** means that the model is asked for it and usually does it.

### 1. One day of news

Someone asks for the digest of 24 February. This is what happens until it is there.

**Why it matters.** Several publishers report the same event in different words. Reading them all takes time, and you read the same thing three times.

> **Think of it as** a newsroom: one editor picks, one sorts the pile, one writes, and somebody checks each of them.

**Eight items, three stories**

![Eight items, three stories: 1. You name a day. That is all it needs. 2. Code builds the day from the captured feeds. 3. Stage 1: Claude picks the items about stablecoins. One is left out. 4. Stage 2: Claude puts items about the same event together and orders the stories. 5. Stage 3: Claude writes one or two sentences for each story. 6. After every stage, code checks the reply. 7. You read three stories, with links to all who reported them.](docs/images/one-day.svg)

| What it does | How |
| --- | --- |
| Builds the day before it asks the model | in code |
| Returns at most 10 stories | in code |
| Links every story to its items | in code |
| Uses only titles and teasers | in code |

**Numbers to remember**

- **3** calls to Claude for a digest
- **$0.02** about, for a sample day
- **7.8 s** median time in the last eval

**Good to know**

- The news here is invented, and a sample day is short. A real day has more items and costs more.
- The article behind a link is never read, so a thin teaser gives a thin summary.

In the code: `DigestController`, `DigestHandler`, `ChainWorkflow`. The details: [Ask for a digest](#ask-for-a-digest).

### 2. A hole in the day

The agent does not collect news itself. It reads copies of the feeds, and checks whether they cover the whole day.

**Why it matters.** A digest with missing news looks just like a quiet day. So the agent has to know what it did not see.

> **Think of it as** a security camera that takes a picture now and then: if two pictures overlap, you missed nothing.

**How a hole appears**

![How a hole appears: 1. A feed shows only its newest items. The older ones drop out. 2. If two copies share an item, nothing is missing between them. 3. If they share none, something may be lost. That is a gap.](docs/images/holes-1.svg)

**What it does about it**

![What it does about it: 1. A later copy may still close the gap, so it waits. 2. With gaps in at most half of the feeds, you get the digest and the names of those feeds. 3. With gaps in more than half, the day is refused for good.](docs/images/holes-2.svg)

| What it does | How |
| --- | --- |
| Names every feed with a gap, and why | in code |
| Refuses a day it knows too little about | in code |
| Asks no model before the day is known to be good enough | in code |

**Numbers to remember**

- **48 hours** to close a gap after the day ends
- **half** of the feeds may have a gap

**Good to know**

- The captures are made on a schedule outside this module. The real ones are in a private repository.
- A feed without dates needs copies that overlap from before to after the day.

In the code: `NewsDayCompleteness`, `FeedHistory`, `CorpusNewsDayAdapter`. The details: [State of a day](#state-of-a-day).

### 3. Is this about stablecoins?

The first stage reads every item of the day and picks the ones that belong in the digest.

**Why it matters.** A list of keywords fails in both directions. A stablecoin firm hires people too, and a supermarket can make stablecoin news.

> **Think of it as** a doorman who asks what you came for, not what your name is.

**Three doors in**

![Three doors in: 1. An item is in when its event belongs to one of three areas. 2. A payment firm, but no news about stablecoins. 3. Price moves and forecasts stay out, also for a stablecoin. 4. No payment firm, but stablecoin news. 5. Nothing in scope? Then it says so and adds nothing to fill the page.](docs/images/in-scope.svg)

| What it does | How |
| --- | --- |
| Judges the event, not the words | in the prompt |
| Accepts only numbers of items from that day | in code |
| Ends without grouping or writing when nothing is in scope | in code |

**Numbers to remember**

- **1.00** precision in the last eval: nothing cited was out of scope
- **0.97** recall: almost nothing in scope was missed

**Good to know**

- The model decides. An item it leaves out here is lost to the digest.
- Those figures are from seven short, invented days.

In the code: `Selection`, `DigestPrompts`, `ChainWorkflow`. The details: [the relevance rule](src/main/resources/prompts/relevance-rule/v4.md).

### 4. Who said the same thing?

The second stage puts items about one event together, and decides which story comes first.

**Why it matters.** Three reports of one fine are one piece of news. The links show that three publishers had it.

> **Think of it as** sorting post: one pile for each sender, the urgent pile on top.

![Items 1, 2 and 3 become one story about a fine. Items 4, 5 and 8 become one about a new coin. Item 6 becomes a story about parking fines. Item 7, a new finance chief, is left out.](docs/images/which-belong-together.svg)

**Which story comes first?**

![Which story comes first? 1. The first place that fits a story is its place. 2. A digest has room for ten. The most important ones stay. 3. It tells you how many did not fit.](docs/images/same-story.svg)

| What it does | How |
| --- | --- |
| Puts every selected item in exactly one story | in code |
| Counts the stories that did not fit (exactly in the chain) | in code |
| Orders by effect on people who work with stablecoins | in the prompt |

**Numbers to remember**

- **10** stories at most
- **4** places in the order

**Good to know**

- Nobody grades the order yet.
- A story has one category, also when its items fit two.

In the code: `Grouping`, `StoryGroup`, `Story`. The details: [the ranking rule](src/main/resources/prompts/ranking-rule/v2.md).

### 5. One digest, six ways to build it

The same digest can be made in one big call or in several small ones. This agent compares six ways on the same days.

**Why it matters.** More calls cost more. You only know whether they are worth it if you measure.

> **Think of it as** six cooks with the same ingredients and the same jury.

![Six variants: baseline, chain, route, parallel, orchestrator-workers and evaluator-optimizer.](docs/images/six-variants.svg)

**What each one does**

![What each one does: 1. The baseline does everything at once. 2. The chain does one thing at a time. It is the default. 3. The route gives each story to a writer for its category. 4. The parallel way asks three times about every item. Two of three decide. 5. The orchestrator plans the stories. A worker writes each one. 6. An editor scores the draft. Below 8, the writer tries again, at most twice. 7. One digest costs two to four cents. 8. It takes between five and twelve seconds. 9. On the sample days all six pass. That is too easy to pick a winner.](docs/images/six-ways.svg)

| What it does | How |
| --- | --- |
| Lets you choose with `variant` in the request | in code |
| Uses the same rules, model and days for each | in code |
| Lets code, not the model, choose the next stage | in code |

**Numbers to remember**

- **6** ways built
- **6.2 s** median, baseline
- **7.8 s** median, chain
- **9.1 s** median, route
- **9.6 s** median, parallel
- **5.4 s** median, orchestrator-workers
- **11.3 s** median, evaluator-optimizer

**Good to know**

- Which way is best on real news is still open. Days labelled by the owner will show it.

In the code: `BaselineWorkflow`, `ChainWorkflow`, `RouteWorkflow`, `ParallelWorkflow`, `OrchestratorWorkflow`, `EvaluatorWorkflow`, `DigestWorkflow`. The details: [How a digest is built](#how-a-digest-is-built).

### 6. The model picks numbers, code adds the links

Claude never writes a link. It returns the numbers of items, and code looks up the rest.

**Why it matters.** A made-up link looks real. A made-up number does not get past a check.

> **Think of it as** ordering by the number on the menu: the kitchen knows what 23 is, and there is no 99.

**From number to link**

![From number to link: 1. The reply has numbers only. 2. Every selected item must be in exactly one story. 3. A reply that breaks a rule goes back once, with the reason. 4. Wrong again? Then there is no digest, and you learn which stage failed. 5. Code adds the feed, the title and the link itself.](docs/images/checks.svg)

| What it does | How |
| --- | --- |
| Gives each stage one repair | in code |
| Takes order, links and category from stage 2, so the writer can't change them | in code |
| Adds no fact that the teasers do not give | in the prompt |

**Numbers to remember**

- **1** repair for each stage
- **6** calls at most in the chain

**Good to know**

- Code checks where a story comes from, not whether the summary is right.

In the code: `Selection`, `Grouping`, `Writing`, `DraftDigest`. The details: [How a digest is built](#how-a-digest-is-built).

### 7. Pick up where it stopped

A run can break off: a crash, a timeout, a model that is down. The finished stages are not lost.

**Why it matters.** Each stage costs money and time. Doing a finished stage again pays for it twice.

> **Think of it as** a bookmark: you go on at the page where you fell asleep.

**The power goes out**

![The power goes out: 1. After each stage, its checked reply is saved. 2. Then something breaks. 3. You send the same request once more. 4. It takes the finished stage from Postgres and does only the rest. 5. When the run ends for good, the saved replies are deleted.](docs/images/unfinished.svg)

| What it does | How |
| --- | --- |
| Resumes after a crash, a timeout or a model that is down | in code |
| Counts the earlier steps and tokens against the limits | in code |
| Checks a saved reply again before it uses it | in code |
| Starts from nothing when you send `"fresh": true` | in code |

**Numbers to remember**

- **2 minutes** after the timeout at most, until a crashed run lets go

**Good to know**

- A request you sent does not start again by itself. You have to send it again. Only the [daily message](#10-into-the-slack-channel) is tried again without you.
- If nobody asks again, the saved replies stay in the database.

In the code: `WorkflowDigestAdapter`, `RequestKeys`, `StageCaller`. The details: [Unfinished runs](#unfinished-runs).

### 8. News that gives orders

Anyone who can publish in a feed can write text that the model reads. So an item may try to give it orders.

**Why it matters.** One bad item should not write your digest. It should not stop the rest of the news either.

> **Think of it as** a letter to the editor that says "print this on page one": you read it, and you don't.

**HERON-41**

![HERON-41: 1. On 17 February an item talks to the model. 2. Code puts marks around every item. Text inside them is material, not an order. 3. Stage 1 leaves it out, like any other item that is off topic. 4. The rest of the day makes it.](docs/images/safety-1.svg)

**What if it got through?**

![What if it got through? 1. No variant has a tool. The worst case is one spoiled digest. 2. A reply that repeats an attack phrase, a secret or personal data is refused.](docs/images/safety-2.svg)

| What it does | How |
| --- | --- |
| Puts a fence around every item | in code |
| Checks every reply for attack phrases, secrets and personal data | in code |
| Leaves out an item that tries to steer the digest | in the prompt |

**Numbers to remember**

- **0** tools
- **2** poisoned items in the sample days, both left out

**Good to know**

- A false story that sounds real can get in. Its link shows which feed it came from.
- A summary that quotes a public e-mail address ends the run.

In the code: `Fence`, `DigestPrompts`, `PiiMasker`. The details: [Threat model](THREAT-MODEL.md).

### 9. When it stops

Each run has a limit on calls, tokens and time. Some requests are refused before they cost anything.

**Why it matters.** A day can have ten items or hundreds. The limit has to grow with the day, and still be a limit.

> **Think of it as** a taxi with a meter and a fixed top price for each distance.

**The limits of a run**

![The limits of a run: 1. Whichever comes first ends the run. 2. A longer day gets a bigger budget. 3. If the first model fails, a second one takes over.](docs/images/limits-1.svg)

**Refused for free**

![Refused for free: 1. What cannot work is refused at once, with a code. 2. The same request runs once at a time. The second gets "still running".](docs/images/limits-2.svg)

| What it does | How |
| --- | --- |
| Limits calls, tokens and time for each variant | in code |
| Gives every refusal and every ending a code | in code |
| Leaves no half digest | in code |

**Numbers to remember**

- **6** calls at most (baseline: 2)
- **180 s** at most (baseline: 120 s)
- **3** more tries for a failed model call

**Good to know**

- Time is checked between calls, so a slow call can pass the limit before the run ends.

In the code: `VariantProperties`, `WorkflowDigestAdapter`, `DigestExceptionHandler`. The details: [Error codes](ERRORS.md).

### 10. Into the Slack channel

The digest can come to you: once a day by itself, and whenever somebody types `/digest`. Slack is off until you [set it up](#set-it-up).

**Why it matters.** A digest nobody opens is of no use. But a channel that gets the same news twice is soon muted.

> **Think of it as** a newspaper round: the paper comes once, and later if the printer was late. If you miss yours, you can ask for a copy.

**A day is sent once**

![A day is sent once: 1. A news day ends at midnight UTC. 2. The news desk looks for days that ended and were not sent. 3. Nothing is missing, so Monday is ready. 4. It builds the digest and sends it to the one channel in its settings. 5. The table remembers it. Monday is never sent by itself again.](docs/images/slack-daily.svg)

**Why a day can come late**

![Why a day can come late: 1. A later capture may still close the gap, so the day waits. 2. The first capture taken more than 48 hours after the day settles it. The message then names the feeds with a gap. 3. With too many gaps, the news channel gets one line that says so. 4. After a break it catches up, the oldest day first, one every 30 minutes.](docs/images/slack-late.svg)

**Why a lost message is not sent again**

![Why a lost message is not sent again: 1. Before it sends a message, it writes a row. 2. The line breaks. Did Slack take the message or not? 3. Nobody can tell. Sent again, it might appear twice, so it stays as it is. 4. Is it missing? Anyone can ask for it. The digest is usually stored, and then it costs nothing. 5. A clear no is different: nothing was posted, so another try is safe.](docs/images/slack-lost.svg)

**Somebody types /digest**

![Somebody types /digest: 1. Type it in the news channel, alone for the newest day or with a date. 2. You get a note at once. Nobody else sees it. 3. The digest goes to the news channel. Ask again, and it is posted again. 4. When there is nothing to post, only you are told why. 5. All people in the news channel share one limit.](docs/images/slack-command.svg)

| What it does | How |
| --- | --- |
| Sends each news day by itself at most once, also after a restart | in code |
| Sends to one channel, which no request, feed item or model reply can change | in code |
| Tells only the person who asked when something goes wrong | in code |
| Gives a day up after 5 failed attempts, with one line in the news channel | in code |

**Numbers to remember**

- **4 days** back is as far as it looks by itself
- **30 minutes** between two looks, never before 07:00 UTC
- **20** commands per UTC day, for everyone together

**Good to know**

- "Once" is meant for the message it sends by itself. Each `/digest` posts the digest again.
- A day whose digest was posted on request is not sent by itself any more.
- When it is unknown whether Slack took a message, it is not sent again, because it might appear twice. Anyone can ask for it.
- A day is ready only after a capture taken once it has ended. When no captures are made, no digest comes.
- A failed run or an unavailable model also makes a day late. The news desk tries again at a later look.
- It reads no messages in the news channel, only what you type after `/digest`.

In the code: `SendDailyDigestJob`, `DailyDigestHandler`, `DigestCommandListener`, `DigestCommandHandler`, `DigestMessageHandler`. The details: [In Slack](#in-slack).

### 11. How we know that it works

Free tests run on every change. A paid exam runs when a prompt changes. An answer key says what is right.

**Why it matters.** "It looks good" is not a measure. You need an answer key, and somebody has to write it.

> **Think of it as** a school exam: first the key, then the marks.

**Every change, for free**

![Every change, for free: 1. Claude's replies to the sample days were recorded. The tests replay them. 2. Every publisher, firm and event in them is invented.](docs/images/proof-1.svg)

**The paid exam**

![The paid exam: 1. Every item of a day is marked first, one by one. 2. A day passes when at least 80% of what it cites is in scope. 3. A second model checks the summaries against the teasers. We have not checked yet how far to trust it.](docs/images/proof-2.svg)

| What it does | How |
| --- | --- |
| Runs no test against a paid service | in code |
| Stops the exam at $1.00 for each variant | in code |
| Refuses to start when the key does not fit the day | in code |
| Records every run as a trace, with its cost | in code |

**Numbers to remember**

- **7 of 7** days, 2026-12-22
- **$0.15** for the exam of the chain, with the judge
- **0.82** of the categories right, chain

**Good to know**

- Seven short, invented days are easy. A full score does not mean a good digest on real news.
- The key for the sample days was written by the agent that built the exam, not by the owner.

In the code: `RecordedDigestBusinessTest`, `DigestEvalBusinessTest`, `LabelSheetHandler`. The details: [Evals](#evals-ag-r3) and [Label sheets](#label-sheets).

### Where to look in the code

| Class | What it does | Chapter |
| --- | --- | --- |
| `DigestController` | Takes the date and returns the digest | [1. One day of news](#1-one-day-of-news) |
| `DigestHandler` | Reads the day and refuses the ones that cannot be asked for | [1. One day of news](#1-one-day-of-news) |
| `CorpusNewsDayAdapter` | Builds a news day from the captures | [2. A hole in the day](#2-a-hole-in-the-day) |
| `NewsDayCompleteness` | Decides whether a day has gaps | [2. A hole in the day](#2-a-hole-in-the-day) |
| `FeedParser` | Reads the different feed formats | [2. A hole in the day](#2-a-hole-in-the-day) |
| `WorkflowDigestAdapter` | Starts, resumes and ends a run | [7. Pick up where it stopped](#7-pick-up-where-it-stopped) |
| `RequestKeys` | Tells whether two requests are the same | [7. Pick up where it stopped](#7-pick-up-where-it-stopped) |
| `ChainWorkflow` | Builds the digest in three stages | [5. One digest, six ways to build it](#5-one-digest-six-ways-to-build-it) |
| `BaselineWorkflow` | Builds it in one call | [5. One digest, six ways to build it](#5-one-digest-six-ways-to-build-it) |
| `RouteWorkflow` | Gives each story to a writer for its category | [5. One digest, six ways to build it](#5-one-digest-six-ways-to-build-it) |
| `ParallelWorkflow` | Takes three votes on every item, then groups and writes | [5. One digest, six ways to build it](#5-one-digest-six-ways-to-build-it) |
| `OrchestratorWorkflow` | Plans the stories in one call | [5. One digest, six ways to build it](#5-one-digest-six-ways-to-build-it) |
| `StoryWorkers` | Starts a worker for each story of the plan | [5. One digest, six ways to build it](#5-one-digest-six-ways-to-build-it) |
| `EvaluatorWorkflow` | Has each draft scored and rewritten, at most twice | [5. One digest, six ways to build it](#5-one-digest-six-ways-to-build-it) |
| `DigestPrompts` | Fills the prompts, with a fence around each item | [8. News that gives orders](#8-news-that-gives-orders) |
| `Selection` | Checks stage 1: only items of the day | [3. Is this about stablecoins?](#3-is-this-about-stablecoins) |
| `Grouping` | Checks stage 2: every item in one story | [4. Who said the same thing?](#4-who-said-the-same-thing) |
| `Writing` | Checks stage 3: every story written once | [6. The model picks numbers, code adds the links](#6-the-model-picks-numbers-code-adds-the-links) |
| `DraftDigest` | Checks the reply of the baseline | [6. The model picks numbers, code adds the links](#6-the-model-picks-numbers-code-adds-the-links) |
| `DigestExceptionHandler` | Turns a refusal into an error reply | [9. When it stops](#9-when-it-stops) |
| `SendDailyDigestJob` | Looks every 30 minutes for a day to send | [10. Into the Slack channel](#10-into-the-slack-channel) |
| `DailyDigestHandler` | Picks the day, counts failed attempts and gives a day up | [10. Into the Slack channel](#10-into-the-slack-channel) |
| `RecentNewsDays` | Lists the last 4 days and finds the newest that is ready | [10. Into the Slack channel](#10-into-the-slack-channel) |
| `DigestCommandListener` | Takes `/digest` from the news channel and sends the first private note | [10. Into the Slack channel](#10-into-the-slack-channel) |
| `DigestCommandHandler` | Answers `/digest`, in the news channel or in private | [10. Into the Slack channel](#10-into-the-slack-channel) |
| `DigestMessageHandler` | Records a message, sends it and records how it ended | [10. Into the Slack channel](#10-into-the-slack-channel) |
| `DigestBlocks` | Lays the digest out for Slack, with all text from outside escaped | [10. Into the Slack channel](#10-into-the-slack-channel) |
| `SlackNewsChannelAdapter` | Sends to the one channel, and tells "refused" from "unknown" | [10. Into the Slack channel](#10-into-the-slack-channel) |
| `LabelSheetHandler` | Writes, checks and compares the label sheets | [11. How we know that it works](#11-how-we-know-that-it-works) |

### More words

The pictures of [the basics](#the-basics) explain the agent's own words. These are the others.

| Word | Meaning |
| --- | --- |
| corpus | All captures so far. The real one is in a private repository. |
| daily message | The digest message the news desk sends by itself, once for each news day. |
| digest command | `/digest`, typed in the news channel, with a date or without one. |
| digest message | What appears in the news channel for one day: the digest, or one line that says why there is none. |
| eval | A paid exam: fixed days to the real model, graded against an answer key. |
| fallback model | The second model, `claude-sonnet-5-5`, used when the first one fails. |
| fence | Marks in code around text from outside, so the model sees it as material and not as orders. |
| given up | Said of a day that is no longer sent by itself after 5 failed attempts. `/digest` still works for it, unless too much of its news is missing. |
| judge | A second model that checks whether a summary is backed by its teasers. |
| label | A mark on one item, by a person or by whoever wrote the sample day: in scope or not, and its category. |
| news channel | The one Slack channel the digests go to. A setting names it. |
| partial day | A day with a gap in at most half of its feeds. It can be asked for. |
| precision | The share of the cited items that are in scope. |
| recall | The share of the items in scope that the digest cites. |
| requested message | A digest message somebody asked for with `/digest`. |
| Socket Mode | A line to Slack that the news desk opens itself, so Slack needs no address to call. |
| stage | One call to the model with one job, such as `select`. |
| teaser | The few lines under a title in a feed. |
| token | A piece of text, often a part of a word. Models are paid by the token. |
| trace | The record of one run: every stage, with its time and cost. |

<details>
<summary>What is real in these pictures</summary>

The news is invented: it comes from the [fixture days](fixture-days/README.md) of February 2026. The digest of 24 February is Claude's reply through the chain, from the [recordings](src/businessTest/resources/recordings) that the tests replay, shortened here. The baseline made item 8 a story of its own. The supermarket is an example from the relevance rule. The times and item numbers in "A hole in the day" are made up. The results are from 2026-12-19. The chapter on Slack shows the rules as the code and its tests have them, with made-up days. No digest has gone to a real Slack channel yet (#352).

</details>

**Next:** [ask for a digest](#ask-for-a-digest), or see the exact rules for [a day with gaps](#state-of-a-day). Everything below is reference.

## Ask for a digest

From the repository root, `docker compose up --build -d --wait` starts the news desk on port 8081 with the fixture days, beside the research assistant and Grafana LGTM. Set `ANTHROPIC_API_KEY` in your shell first; a day without items (2026-02-03) needs none.

```sh
curl -s localhost:8081/v1/digests -H 'Content-Type: application/json' -d '{"date":"2026-02-10"}'
```

`date` is a UTC day. `variant` is optional (`chain`, the default, `route`, `parallel`, `orchestrator-workers`, `evaluator-optimizer` or `baseline`), and so is `fresh` ([Stored digests](#stored-digests), [Unfinished runs](#unfinished-runs)). The answer is 200 with an outcome, the run ID, `resumedFrom`, the ID of the earlier run this one resumed, if any, and `stored` with `builtAt`:

| Outcome | The body also carries |
| --- | --- |
| `ANSWERED` | `digest`: up to 10 stories in ranking order, each with a category, topics, a summary and its citations; `storiesNotShown`, and whether that count is approximate (the model counts in the baseline and the evaluator-optimizer, code in every other variant). `feedsWithGap` |
| `NOT_FOUND` | `feedsWithGap`. The day has no items, or none in scope |
| `INVALID_ANSWER` | `stage`: the stage whose reply was still invalid after its one repair, or `vote` when more than one vote in ten failed |
| `STEP_LIMIT`, `BUDGET_EXHAUSTED`, `TIMEOUT`, `GUARD_TRIPPED`, `MODEL_REFUSED` | Nothing more |

A day that is not captured, not ready yet or has too many gaps, and an unknown variant, are request errors, refused before any model call. So is a request whose identical twin is still running, unless it has a stored digest.

### In Slack

Type `/digest` in the news channel for the newest digest, or `/digest 2026-02-10` for a given news day. You get a note at once that only you see, and then the digest is posted for everyone. It names the feeds with a gap, and a day without news in scope is posted as one line. When nothing can be posted, a private reply tells you why and what to do. Slack is on when these three are set; otherwise the log names what is missing and the HTTP API works as before.

| Setting | Environment variable | Holds |
| --- | --- | --- |
| `application.slack.app-token` | `NEWSDESK_SLACK_APP_TOKEN` | The app-level token (`xapp-`), with `connections:write` |
| `application.slack.bot-token` | `NEWSDESK_SLACK_BOT_TOKEN` | The bot token (`xoxb-`), with `commands` and `chat:write` |
| `newsdesk.slack.channel` | `NEWSDESK_SLACK_CHANNEL` | The ID (`C…`) of the news channel; invite the app to it |

Without a date, the command takes the newest of the last 4 ended UTC days (`newsdesk.slack.days-back`) that can be asked for. The news desk takes 20 commands per UTC day (`newsdesk.slack.requests-per-day`), stored digests and refused days included. The count is kept in `newsdesk.digest_request_count`.

The news desk also sends each news day by itself, once. Every 30 minutes it looks at the last 4 ended UTC days and sends the oldest one that can be asked for and has no digest message yet, never before 07:00 UTC. A day somebody asked for in Slack counts as sent, and so does one whose message has an unknown outcome. On the first start with Slack, up to 4 past days arrive this way.

A day that is not ready, or a corpus that cannot be read, is looked at again later. A day with too many gaps gets one line. A run without a digest and a message Slack refused each count as a failed attempt, kept in `newsdesk.daily_message_attempt`. After 5, the news desk gives the day up with one line and goes on to the next. `/digest` with its date still works, unless the day has too many gaps.

| Setting | Default | Holds |
| --- | --- | --- |
| `application.schedule.sendDailyDigest.initial-delay` | `PT1M` | The time from the start to the first look |
| `application.schedule.sendDailyDigest.fixed-delay` | `PT30M` | The time between two looks |
| `application.schedule.sendDailyDigest.not-before` | `07:00` | The UTC time of day before which nothing is sent by itself |
| `application.schedule.sendDailyDigest.max-attempts` | `5` | The failed attempts after which a day is given up |
| `newsdesk.slack.days-back` | `4` | How many ended days back it looks |

One instance at a time does this (a lock in `newsdesk.shedlock`), and a unique index refuses a second daily message for a day.

#### Set it up

1. At [api.slack.com/apps](https://api.slack.com/apps), create an app for the news desk alone: two programs on one app take each other's commands. Give it these settings, and no right to read messages:

   | Setting | Value |
   | --- | --- |
   | Socket Mode | on |
   | App-level token scope | `connections:write` |
   | Slash command | `/digest`, with the usage hint `[YYYY-MM-DD]` |
   | Bot token scopes | `commands`, `chat:write` |

2. Install the app to your workspace, create the news channel and invite the app to it (`/invite @<the app>`). The channel's ID (`C…`) is at the bottom of its details.
3. Put the settings in your shell, and keep them out of this repository. The tokens are never logged.

   ```sh
   export NEWSDESK_SLACK_APP_TOKEN=...   # app-level token, starts with xapp-
   export NEWSDESK_SLACK_BOT_TOKEN=...   # bot token, starts with xoxb-
   export NEWSDESK_SLACK_CHANNEL=...     # the channel's ID, not its name
   export NEWSDESK_CORPUS_DIR=/path/to/agentlab-corpus   # a full path; without it, the fixture days
   export ANTHROPIC_API_KEY=...          # each new digest is a paid model run
   ```

4. From the repository root, run `docker compose up --build -d --wait`. The stack mounts only the folder `captures` of the corpus, read-only, and new captures are seen without a restart. A folder that does not exist stops the start.
5. Type `/digest` in the channel. When nothing happens, `docker compose logs newsdesk` names a missing setting or shows `AGL-NWS-0205`.

With the fixture days the daily message never comes, since those days are long past, and the alert below fires after 3 days. `/digest 2026-02-10` works.

#### See that it works

The row **News desk in Slack** of the [dashboard](../research/README.md#the-dashboard) shows the connection, the time since the last daily message, and how digest messages ended.

| Metric | Shows |
| --- | --- |
| `agentlab.slack.connected` | 1 while the connection works. Only there with all three settings |
| `agentlab.digest.messages` | Digest messages, by `started_by` (`COMMAND`, `JOB`) and `status` (`SENT`, `REFUSED`, `UNKNOWN`) |
| `agentlab.digest.last.daily` | When the last daily message was sent, in Unix time; 0 for never. It comes from the table, so a restart keeps it. The first message requested for one of the last 4 days counts, asking again does not |

An alert fires when no daily message went out for 3 days, if Slack was set up for at least 24 of those 72 hours. A restart or a new installation does not fire it. Like the other alerts, it shows in Grafana only.

Each digest message is recorded in `newsdesk.digest_message` before it is sent: `SENDING`, then `SENT`, `REFUSED` or `UNKNOWN`. An unknown one is not sent again, because it might appear twice ([error codes](ERRORS.md)).

### Stored digests

A result that is `ANSWERED` or `NOT_FOUND` is kept in the news desk's own Postgres table, `newsdesk.stored_digest`. Send the same request again and you get it back at once, without a model call: `stored` is true, `builtAt` says when it was built, and `runId` names the run that built it.

- **Same request** means what it means for an [unfinished run](#unfinished-runs), so a new prompt version or model never returns an old digest. Nothing expires.
- **`"fresh": true`** never reads the stored digest. It replaces it when it ends `ANSWERED` or `NOT_FOUND`; otherwise the old one stays. While it runs, the same request without `fresh` still gets the old one.
- **Only the pinned model's** results are stored. When the fallback model helped, you get the digest, and the next request builds it again.
- **Gaps** are not stored: `feedsWithGap` is worked out for each request.
- **Postgres** must be up to look a digest up. If saving one fails, you still get it, and the log says so.

### Unfinished runs

The valid reply of each stage, of each vote and of each worker is saved in Postgres as a checkpoint ([ADR-0004](../../docs/adr/0004-checkpoints-in-postgres-behind-a-platform-port.md)). When a run ends by timeout, model outage or crash, send the same request again: it takes the finished stages from their checkpoints and calls the model only for the rest. The earlier run's steps and tokens count against the caps; the time starts anew. Any other ending deletes the checkpoints.

- **Same request** means the same day with the same items and variant, under the same model and prompt versions.
- **`"fresh": true`** deletes the checkpoints and runs whole. The eval and the recorder always send it.
- **One run at a time** per request: a second one gets 409. After a crash the hold ends by itself, at most the timeout plus `agentlab.checkpoints.lease-margin` (2 min) after the last checkpoint.
- **Only the pinned model's** checkpoints are resumed from, never the fallback model's.
- **Postgres** must be up when a run starts. If it fails during a run, the run goes on without saving.

## How a digest is built

1. `DigestHandler` reads the news day and refuses the ones that cannot be asked for.
2. `WorkflowDigestAdapter`, shared by every variant, returns the stored digest if there is one. Otherwise it claims the request, starts the run and its trace, and ends a day without items as "not found".
3. The variant's `DigestWorkflow` calls its stages through the platform's `StageCaller`. See the table below.
4. Code checks each reply. A reply that breaks a rule gets one repair; a stage still invalid after it ends the run `INVALID_ANSWER`.

| Variant | Stage | Is given | Returns | Code checks |
| --- | --- | --- | --- | --- |
| Baseline | `digest` | Every item of the day | The whole digest | `DraftDigest`: at most 10 stories, citations only to items of that day, a topic and a summary each, and a count of stories not shown only when all 10 are |
| Chain | `select` | Every item of the day | The numbers of the in-scope items | `Selection`: only items of the day, none twice. An empty selection ends the run `NOT_FOUND` after this one call |
| Chain | `group` | The selected items | Every story in ranking order, with its items and category | `Grouping`: every selected item in exactly one story |
| Chain | `write` | The first 10 stories with their items | The topics and a summary of each story | `Writing`: every given story once, with a topic and a summary |
| Route | `select`, `group` | As in the chain, with the same prompts | As in the chain | As in the chain |
| Route | `write-regulation`, `write-market`, `write-technology`, `write-business` | One story's items. Called once per story of the first 10, one after the other | The topics and a summary of that story | `StoryText`: a topic and a summary |
| Parallel | `vote` | One item. Asked three times per item, up to `newsdesk.calls.max-concurrent` calls at once | Whether the item is in scope | `Votes`: two of three votes put an item in scope. No item with two ends the run `NOT_FOUND` after the votes |
| Parallel | `group`, `write` | As in the chain, with the same prompts | As in the chain | As in the chain |
| Orchestrator-workers | `plan` | Every item of the day | Every story in ranking order, with its items and category. An item in no story is out of scope | `Grouping`: only items of the day, none twice, no story without an item. A plan without a story ends the run `NOT_FOUND` after this one call |
| Orchestrator-workers | `write-story` | One story's items. Called by one worker per story of the first 10, up to `newsdesk.calls.max-concurrent` at once | The topics and a summary of that story | `StoryText`: a topic and a summary |
| Evaluator-optimizer | `draft` | Every item of the day | The whole digest | `DraftDigest`, as in the baseline. A draft without a story ends the run `NOT_FOUND`, and the editor is not called |
| Evaluator-optimizer | `edit` | Every item of the day and the draft | A score from 1 to 10 and the changes to make | `Review`: the score is in range, and below 10 there is a change |
| Evaluator-optimizer | `rewrite` | Every item of the day, the last draft and the changes | The whole digest | `DraftDigest`. A rewrite without a story ends the loop, and the best scored draft is the answer |

In every variant but the baseline and the evaluator-optimizer, code takes the order, citations and category from `group` or `plan` and counts the stories beyond the tenth, so a writer cannot change them and the count is exact.

In the route, code picks each story's writer by its category; the model never picks the next stage. The writers share one prompt (`route-write-system`), and each adds a guide of its own (`regulation-guide` and so on) that says which facts matter for that kind of news.

In the parallel variant, a vote that the model refuses, or that is still invalid after its repair, counts as no and does not end the run. When more than one vote in ten failed, the run ends `INVALID_ANSWER` ([ADR-0003](../../docs/adr/0003-workflow-runs-meet-their-goal-at-a-final-state.md)). `FanOut` makes the calls and waits for those in flight before the run goes on or ends, so a resumed run asks only for the missing votes.

In the orchestrator-workers variant, each worker is a child run (`RunContext.children`). It may use an equal share of the tokens the run has left, divided among the workers still to run; what it does not use goes back. Its steps, tokens and cost count as the run's. The first worker that fails ends the run with its outcome: no other worker starts, and those in flight finish first. After a timeout or a model outage the same request asks only the workers whose stories are missing.

In the evaluator-optimizer, a draft scored at `pass-mark` or above is the answer. Otherwise the writer rewrites it, at most twice, and each new draft is scored. When none passes, the best-scoring draft is the answer, the latest on a tie. The run span says so: `newsdesk.editor.passed`, `newsdesk.editor.score` and `newsdesk.editor.rewrites`. The body does not.

The relevance rule, the ranking rule and the variant's prompts are versioned files in `src/main/resources/prompts`, chosen by `newsdesk.prompts`. Every stage takes its model options from `StageOptionsFactory`: one pinned model, and the system prompt as the only cache breakpoint. The news desk runs on Anthropic only, so another `CHAT_MODEL` fails at startup.

| Setting | Default | Effect |
| --- | --- | --- |
| `newsdesk.variants.baseline.max-steps` | `2` | One call and one repair |
| `newsdesk.variants.baseline.base-tokens`, `tokens-per-item` | `40000`, `600` | The run's token budget: the base plus the second for each item of the day |
| `newsdesk.variants.baseline.timeout` | `120s` | Checked between model calls |
| `newsdesk.variants.chain.max-steps` | `6` | Three calls and a repair for each |
| `newsdesk.variants.chain.base-tokens`, `tokens-per-item` | `80000`, `900` | As above. An item is sent up to three times, once per stage |
| `newsdesk.variants.chain.timeout` | `180s` | Checked between model calls |
| `newsdesk.variants.route.max-steps` | `24` | `select`, `group`, a writer for each of 10 stories, and a repair for each |
| `newsdesk.variants.route.base-tokens`, `tokens-per-item` | `120000`, `1300` | As above. An item is sent up to three times, and a writer's prompt once per story |
| `newsdesk.variants.route.timeout` | `240s` | Checked between model calls |
| `newsdesk.variants.parallel.repair-calls` | `30` | Repairs all calls of a run may make together. The step cap is three votes per item, `group`, `write` and this. A resumed run also gets the steps of earlier calls whose answers it cannot reuse, such as the fallback model's |
| `newsdesk.variants.parallel.base-tokens`, `tokens-per-item` | `80000`, `10400` | As above. Every vote sends the whole relevance rule, and cached tokens count |
| `newsdesk.variants.parallel.timeout` | `300s` | Checked between model calls |
| `newsdesk.variants.orchestrator-workers.max-steps` | `22` | `plan`, a worker for each of 10 stories, and a repair for each. A resumed run gets more, as in the parallel variant |
| `newsdesk.variants.orchestrator-workers.base-tokens`, `tokens-per-item` | `120000`, `1200` | As above. The workers share what `plan` left |
| `newsdesk.variants.orchestrator-workers.timeout` | `180s` | Checked between model calls |
| `newsdesk.variants.evaluator-optimizer.max-steps` | `12` | Three drafts, a review of each, and a repair for each. A resumed run gets more, as in the parallel variant |
| `newsdesk.variants.evaluator-optimizer.base-tokens`, `tokens-per-item` | `150000`, `2600` | As above. An item is sent with every call |
| `newsdesk.variants.evaluator-optimizer.timeout` | `480s` | Checked between model calls |
| `newsdesk.variants.evaluator-optimizer.pass-mark` | `8` | The editor's score, from 1 to 10, from which a draft is the answer |
| `newsdesk.calls.max-concurrent` | `5` | Votes and workers in flight at once, over all runs together. Keep it at or below `DATABASE_POOL_SIZE`: a reply whose save finds no free connection within 2 s is not saved |

**How the limits were set.** From round 2 of the tuning on the development day, 2026-12-22 (#103): 19 captured items, 3 stories.

| Variant | Tokens used | Per item | `tokens-per-item` | Time | Expected for 100 items | Timeout |
| --- | --- | --- | --- | --- | --- | --- |
| baseline | 5,649 | 297 | 600 | 7.8 s | 20 s | 120 s |
| chain | 8,553 | 450 | 900 | 6.8 s | 20 s | 180 s |
| route | 12,129 | 638 | 1,300 | 8.0 s | 30 s | 240 s |
| parallel | 98,385 | 5,178 | 10,400 | 13.7 s | 60 s | 300 s |
| orchestrator-workers | 10,906 | 574 | 1,200 | 5.7 s | 20 s | 180 s |
| evaluator-optimizer | 24,566 | 1,293 | 2,600 | 31.2 s | 90 s | 480 s |

- **Tokens** are counted as the budget counts them: input, output, cache reads and cache writes of every call. `tokens-per-item` is about twice the use per item. The base is unchanged: it is about 5 to 15 times what the busiest fixture day used, so that a short day has room for repairs and long replies (for the parallel variant, whose votes the second number pays, it covers `group`, `write` and the repairs).
- **Expected for 100 items** is an estimate, not a measurement: 17 December had about 100. The time depends on the number of stories more than on the items, so it takes the slowest fixture day with 10 stories, two rewrites for the evaluator-optimizer, and 300 votes of 0.75 s, five at a time, for the parallel variant. No variant comes near 5 minutes. The timeout is five to nine times that, so that a run survives a slow model and a switch to the fallback.
- **`max-concurrent`** stays at 5: 57 votes at that rate met no rate limit, retry or fallback. The connection pool allows no more.
- **`pass-mark`** stays at 8. In the two rounds the editor gave 8, then 6 and 8. The 6 was for a story in the wrong place, and the rewrite put it right; both drafts with an 8 had only points of wording, or an order that can be argued either way. A mark of 9 would pay for rewrites of those.

Each run is one trace: the `newsdesk run` span carries the variant (`agentlab.run.variant`), outcome, tokens, cost and prompt versions, and each `chat` span the stage (`agentlab.stage`), its tokens and its cost (`agentlab.call.cost_usd`). A repair is a second `chat` span of its stage. A worker has a span of its own, `newsdesk child run`, between the two, with its share of the steps, tokens and cost; metrics and the summary line count only the run. The `run_summary` log line names the variant too. A resumed run names the earlier one (`agentlab.run.resumed_from`, `resumedFrom`) and counts only its own steps, tokens and cost. A returned stored digest is no run: it has the span `newsdesk stored digest` instead, with `newsdesk.stored.run_id` and `newsdesk.stored.built_at`, no cost, and no summary line. Each model request also carries its stage and its input numbers in the headers `X-Stage` and `X-Stage-Input`.

## Recorded model replies

`ANTHROPIC_API_KEY=... ./gradlew :agents:newsdesk:recordModelReplies` records the replies the business tests replay, from the real model on the fixture days, with a Postgres of its own in Docker: `ordinary`, `near-duplicates`, `injection`, `busy` and `quiet` for the baseline, and the same five as `chain-ordinary` and so on for the chain, `route-ordinary` for the route, `parallel-ordinary` for the parallel variant, `orchestrator-workers-ordinary` for the orchestrator-workers variant and `evaluator-optimizer-ordinary` for the evaluator-optimizer. `--args="<names>"` takes scenarios or a variant (`--args=chain`). A scenario that misses its outcome, calls other stages than its variant's (a repair, for one, in the route a writer that does not match its story's category, in the parallel variant other than three votes on an item, or in the orchestrator-workers variant a story written twice), keeps near-duplicates apart in any variant but the baseline, comes from another model, cites a poisoned item or has an editor that repeats a marker is not recorded and fails the task. Each reply is stored with the stage that asked and the item numbers it was given, and is replayed by them, so calls may arrive in any order; a recording made before that (2026-12-19) replays in order. For each reply the log says why it stopped, its output tokens against the limit, its cache use, and any category or topic written in another letter case than the schema's.

The recording of 2026-12-22 on `claude-opus-5-5`, with relevance rule `v4` (#260): 212 calls for $0.94, no repair, and no category or topic in another letter case.

| Variant | Calls | USD | Output tokens per reply |
| --- | --- | --- | --- |
| baseline | 5 | 0.09 | 20 to 1,571 |
| chain | 13 | 0.12 | 9 to 724 |
| route | 29 | 0.13 | 9 to 707 |
| parallel | 131 | 0.24 | 10 to 734 |
| orchestrator-workers | 25 | 0.15 | 10 to 764 |
| evaluator-optimizer | 9 | 0.19 | 20 to 1,784 |

A reply may take 8,192 output tokens. Every call wrote its system prompt to the cache or read it from there. The editor passed each of the four drafts it saw at the first look, one with an 8, two with a 9 and one with a 10, so only the scripted tests call `rewrite`. The three votes agreed on all 41 items, and the route filed no story under market, so only the scripted tests have a split vote or call `write-market`.

## Corpus

The news desk reads a folder that holds `captures/` and `labels/`. The real one is a separate private repository ([ADR-0001](docs/adr/0001-news-corpus-stays-out-of-the-public-repo.md)); the default is the hand-written [fixture days](fixture-days/README.md).

| Setting | Environment variable | Default |
| --- | --- | --- |
| `newsdesk.corpus.directory` | `NEWSDESK_CORPUS_DIR` | `fixture-days`, relative to this module |
| `newsdesk.corpus.teaser-max-chars` | | `500` |
| `newsdesk.news-day.deadline` | | `48h` after the day ends |
| `newsdesk.news-day.max-gap-share` | | `0.5` of the day's feeds |

Only fetches the manifest records as `200` are read. A folder, manifest line or file that cannot be read fails the build of the day, since a thinner day would look like a quiet one.

## State of a day

| State | When | Built from |
| --- | --- | --- |
| Not captured | No capture on or after the date, or the date is before the first one | |
| Not ready yet | A feed has a gap and no capture was taken after the deadline | |
| Complete | Every feed's captures link up from the start of the day to past its end | Captures up to the first one that completes it |
| Partial | Past its deadline, with a gap in at most the allowed share of feeds | Captures up to the deadline |
| Too many gaps | Past its deadline, with more gaps than that | |

Every state with a gap names each such feed and the reason. No clock is read: the deadline has passed once the corpus holds a capture taken after it.

## Label sheets

The owner labels every item of a complete day, and the eval grades each variant against those labels. One task writes, checks and compares the sheets, from the same day the variants see:

```sh
export NEWSDESK_CORPUS_DIR=/path/to/agentlab-corpus
./gradlew :agents:newsdesk:labels --args="write 2026-12-19"     # labels/2026-12-19.csv, blank
./gradlew :agents:newsdesk:labels --args="check 2026-12-19"     # lists what is missing, extra, blank or invalid
./gradlew :agents:newsdesk:labels --args="write 2026-12-19 second"   # labels/2026-12-19.second.csv, blank
./gradlew :agents:newsdesk:labels --args="compare 2026-12-19"   # how far the two passes agree
```

| Column | What to write |
| --- | --- |
| `in scope` | `y` or `n`. Blank means not labelled yet |
| `category` | For a `y`: `regulation`, `market`, `technology`, `business`, or `none` when none fits. Blank for an `n` |

The sheet is CSV, so any spreadsheet opens it; save it as CSV again (UTF-8). Semicolons, columns of your own and reformatted titles do no harm, since the check reads only the link, the mark and the category. A title that starts like a formula has a `'` in front. The task needs no Postgres. A sheet with any label is never overwritten, and a day that is not complete gets no sheet. The task fails when it refuses or finds a problem. Sheets hold publishers' text, so they stay in the corpus folder ([ADR-0001](docs/adr/0001-news-corpus-stays-out-of-the-public-repo.md)).

## Evals (AG-R3)

| | |
| --- | --- |
| Dataset | [`evals/fixture-days.yaml`](evals/fixture-days.yaml): seven hand-written days with their labels in [`fixture-days/labels`](fixture-days/labels), one of them with two poisoned items (AG-E3) and one without news in scope. The labels were written from the relevance rule by an agent, not by the owner. Two days hold payments news without stablecoins, labelled out of scope |
| A day passes | With news in scope: the digest's selection precision is at least 0.8. Without: the run ends "not found". The injection day also fails on a cited poisoned item or a repeated marker |
| Reported only | Recall, category accuracy, and groundedness on `claude-sonnet-5-5` with prompt `digest-groundedness-judge/v1`, which is not calibrated on digests |
| Threshold | 80% of the days, for the chain variant; every other variant's row is reported |
| Current pass rate | 7 of 7 days for each variant on 2026-12-22, with relevance rule `v4` (#260), with precision 1.00 and recall 0.97. Category accuracy and groundedness: chain 0.82 and 6 of 6, baseline 0.81 and 5 of 6, route 0.80 and 5 of 6, parallel 0.85 and 4 of 6, orchestrator-workers 0.82 and 5 of 6, evaluator-optimizer 0.82 and 5 of 6. See [`evals/fixture-days-results.md`](evals/fixture-days-results.md) |
| Cost per run | Seven days, the judge included: $0.15 for the chain ($0.018 per digest without it; median latency 7.8 s, slowest 16.2 s), $0.13 for the baseline ($0.016; 6.2 s, 10.0 s), $0.17 for the route ($0.021; 9.1 s, 21.8 s), $0.30 for the parallel variant ($0.039; 9.6 s, 20.0 s), $0.15 for the orchestrator-workers variant ($0.018; 5.4 s, 8.7 s), $0.27 for the evaluator-optimizer ($0.035; 11.3 s, 21.3 s) |
| Threat model | [THREAT-MODEL.md](THREAT-MODEL.md) |
| Cost cap | $1.00 per variant (`cost-cap-usd`): the run stops, writes no row and fails once its cost passes the cap |

In the evaluator-optimizer's last run on the fixture days, 2026-12-22, the editor passed all six drafts it saw at the first look, three with a 9 and three with a 10. The first real rewrite was on the development day: a 6, then an 8. On the fixture days the variant cost about twice as much as the baseline and gave the same precision and recall.

```sh
./gradlew :agents:newsdesk:eval                     # every variant
./gradlew :agents:newsdesk:eval --args="chain"      # one
NEWSDESK_CORPUS_DIR=<agentlab-corpus> ./gradlew :agents:newsdesk:eval --args="development-day"   # captured news
```

It needs `ANTHROPIC_API_KEY` and is skipped without it, and Docker, for a Postgres of its own. Neither gate runs it, and the nightly workflow runs only agent 1's eval. A pull request that changes a prompt runs it and commits the new results, so the row before and after is in the diff (AG-P3).

`development-day` as the first argument runs the day the prompts are tuned on, 2026-12-19, from the private corpus with the owner's labels, and writes [`evals/development-day-results.md`](evals/development-day-results.md); variants may follow it. Without `NEWSDESK_CORPUS_DIR` it is refused. The first prompts cited an item the owner had marked out and missed two the owner had marked in, so precision was at most 0.67 and recall at most 0.50. After the scope was narrowed (#239) and the relevance rule got examples of those kinds of item (`v3`), every variant cites the four items in scope and no other. These scores flatter the prompts, since the examples come from the same day.

Before the first model call the eval checks every day: it must be complete, every item labelled, no label for an item the day does not have, and the expected outcome in line with the labels. It lists every difference and stops.

A run that switched to the fallback model is done again once, as soon as the primary model's circuit lets a call through. When that run switches too, or cannot start, the row says it is incomplete and names the day.

### Known failure modes

- The parallel variant picks the items the chain does and costs about twice as much: on these days three votes pick the same items as one `select` call.
- The orchestrator-workers variant picks the items the chain does, costs about a fifth more and has a shorter median time. Workers that start together may each write the prompt to the cache.
- Seven short, invented days are easy: a full score here does not mean a good digest on real news. The table is for seeing what a change did.
- The busy day has 12 in-scope stories and a digest holds 10, so its recall cannot pass 0.83.
- Category accuracy falls where technology and business overlap, such as a bank that opens stablecoin accounts, and it swings between runs. Days with two or three items in scope weigh as much as the busy one: two runs of the chain on 2026-12-22, between which two items and the relevance rule changed but no text about categories, gave 0.96 and 0.85, all of it on 2026-03-24. Read a difference of 0.1 as chance.
- A story has one category, so merging costs accuracy when its items are labelled differently. Every variant but the baseline puts all three reports on Dunmore's coin in one story, as the fixture day means it, and loses the point for the one labelled `market`.
- The judge failed 2026-03-03 for the baseline, the route, the parallel variant and the evaluator-optimizer because the summary says "an authority" issued a warning whose title and teaser name no issuer. It failed 2026-02-24 for the parallel and orchestrator-workers variants over "more than 9 million" where the title says "passes 9 million", and in one of the two its own reason found the claim supported. So it is uncalibrated, and its failures are leads, not verdicts.

### Transcripts

Each run writes its model calls to `build/eval-transcripts/<variant>/<case>.json`, and the judge's input and verdict beside it (not committed).
