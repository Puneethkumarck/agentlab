# Team Slack agent (agent 3)

Repodesk is a Slack bot that answers your team's questions about one GitHub repository. Ask "How many items fit in one order?" or "Why is main red?" in a channel, and it looks in the code, documents, issues, pull requests and CI runs. Then it replies in the thread, in plain words, with links to what it read.

It is for everyone on the team, developer or not. It saves you from searching the repository yourself, or from interrupting someone who knows.

**How you use it**

| You | The agent |
| --- | --- |
| Mention it with a question | Answers in the thread |
| Ask the channel, without a mention | Answers if the repository can tell; adds 👀 if it is not sure, and answers if someone adds 👀 too |
| Ask a follow-up in the thread | Answers with the earlier messages in mind |
| Chat about something else, without a mention | Stays silent |

**What it does not do:** it changes nothing on GitHub, reads no other repository and takes no direct messages. It can be wrong, so open the links when it matters. An answer costs about $0.07, and it stops for the day at $20.

> **Before you invite it to a channel:** assume that every message written there leaves Slack. A message that does not mention the agent goes to TypeSafe, which decides whether it needs an answer. Questions go to Anthropic, which answers them. Both also get the earlier messages of the thread. New messages with a secret or personal data that the code recognises are held back, but the earlier ones are not checked ([Screening](docs/messages.md#screening)).

It has been live since 2026-12-20. To run your own, [try it without keys](#try-it-without-keys), then [start it](#start-it) in a private test channel. Go through the [go-live checklist](docs/go-live.md) before you invite it anywhere else.

## The story in pictures

> **In one line:** ask in Slack, and get one answer in the thread, in plain words, with links to the proof.

This guide is also an [interactive page](https://claude.ai/artifact/WmPFZZikkkt212E3cmV9zR) where you can tap the map and the words. It opens only for people it is shared with.

![A map of the agent. Your channel holds the question, the offer and the thumbs. Then the agent decides whether to speak, with its notebook, the screening and the daily cap. It looks things up in code, issues, CI runs and the thread, within limits and with checks. The reply has plain words, a table and a diagram. Tests, evals, a dashboard and traces show whether to trust it. Outside are Slack, GitHub, Claude and Jev.](docs/images/map.svg)

In the drawings, blue is you and your team, green the agent, purple everything outside, amber limits and checks, yellow data and money, and red what is stopped or fails.

- [The basics](#the-basics)
- [1. One question, start to finish](#1-one-question-start-to-finish)
- [2. Save first, then say "got it"](#2-save-first-then-say-got-it)
- [3. Is this one for me?](#3-is-this-one-for-me)
- [4. The polite 👀](#4-the-polite-)
- [5. Looking it up in GitHub](#5-looking-it-up-in-github)
- [6. Finish before the limit does](#6-finish-before-the-limit-does)
- [7. The model writes, code checks](#7-the-model-writes-code-checks)
- [8. What a reply looks like](#8-what-a-reply-looks-like)
- [9. When something breaks](#9-when-something-breaks)
- [10. The purse](#10-the-purse)
- [11. Tricks it does not fall for](#11-tricks-it-does-not-fall-for)
- [12. Thumbs and dials](#12-thumbs-and-dials)
- [13. How we know that it works](#13-how-we-know-that-it-works)
- [Where to look in the code](#where-to-look-in-the-code)
- [More words](#more-words)

### The basics

The agent's own words. The [glossary](CONTEXT.md) defines them exactly.

![The agent's own words: 1. It reads every channel it was invited to, and anyone there may ask. It takes no direct messages. 2. The answer goes under the question, so the channel stays quiet. Ask a follow-up there, and it knows what you were talking about. 3. Something the repository can answer. You may name the agent with @, but you don't have to. 4. Every message without a mention gets one of three decisions. 5. When it is not sure, it adds 👀 instead of guessing. 6. A row in its notebook. It holds IDs, a status and times, never what you wrote. 7. One reply, always in this order. 8. It follows from the question, never from who asks. 9. A picture of a flow, posted after the answer. The answer makes sense without it. 10. Each thing it reads gets a number. The answer names the numbers it rests on. 11. When the jar is full, the agent says so once in a channel and rests until 00:00 UTC. 12. Add 👍 or 👎 to an answer. People read the 👎 ones.](docs/images/basics.svg)

In the lists below, **in code** means that a rule holds whatever the model writes. **In the prompt** means that the model is asked for it and usually does it.

### 1. One question, start to finish

Someone asks in Slack how many items fit in one order. This is what happens until the answer is there.

**Why it matters.** People stop to ask a developer for things the repository already knows. The agent looks them up and shows where it looked.

> **Think of it as** a librarian: you ask at the desk, they walk to the shelves, and they come back with the answer and the page numbers.

**How many items fit in one order?**

![How many items fit in one order? 1. You ask in the channel. No command, no form. 2. The agent adds ⏳ to your message, so you know that it is looking. 3. It searches the code and opens the file. 4. The number is there. The agent notes which source it came from. 5. It looks for the reason too. Nobody wrote one down, and the answer will say so. 6. Before anything is posted, code checks that the sources it names were really read. 7. One reply in your thread, and the ⏳ goes.](docs/images/one-question.svg)

| What it does | How |
| --- | --- |
| Answers from code, documents, issues, pull requests and CI runs | in code |
| Reads one repository, on its main branch | in code |
| Links every answer to what it read | in code |
| Says so when no reason is written down | in the prompt |

**Numbers to remember**

- **8.8 s** median time of an answer in the last eval
- **$0.07** about, for one answer
- **1** reply per question

**Good to know**

- The exam reads a saved copy, which is quick. In the live channel on 2026-12-20, 95% of answers came within 1.3 minutes.
- This question comes from a recording that the tests replay, on a made-up shop. The answer is shortened.

In the code: `MentionHandler`, `QuestionReplier`, `ToolLoopAnswerAdapter`. The details: [How a Slack message is handled](docs/messages.md).

### 2. Save first, then say "got it"

Before the agent does anything with a message, it writes its ID into a notebook. Only then does it tell Slack that the message arrived.

**Why it matters.** Slack never repeats a message it knows was received. If the agent said "got it" and then crashed, your question would be lost.

> **Think of it as** a waiter who writes your order down before saying "coming right up".

**A message comes in**

![A message comes in: 1. Slack sends the message through Socket Mode, a line that the agent keeps open. 2. The ID goes into Postgres. The text does not. 3. Now the agent acknowledges it, and Slack won't send it again. 4. If Slack does send it twice, the ID is there already and nothing more happens.](docs/images/save-first-1.svg)

**Then the power goes out**

![Then the power goes out: 1. The agent stops while it works on message 42. 2. After the restart it takes every unfinished ID and looks in the thread for a reply of its own. 3. A reply it finds is never posted twice. Without one, it reads your question from Slack again and starts over.](docs/images/save-first-2.svg)

| What it does | How |
| --- | --- |
| Handles each message once, also after a restart | in code |
| Works on each message separately, so a slow answer holds up no other | in code |
| Checks the line to Slack and opens it again when it drops | in code |
| Leaves out bots, edited messages and direct messages | in code |

**Numbers to remember**

- **5 s** between checks of the line
- **10 s** wait after a failed connection
- **0** words of yours in the database

**Good to know**

- Run one agent per database. Two would pick up each other's work.
- A question that starts over is paid for twice.
- If two questions in one thread are open at a crash, the wrong one can count as answered.

In the code: `SlackSocket` (in `platform-slack`), `DeliveryHandler`, `PickUpHandler`, `DeliveryRepositoryAdapter`. The details: [What it records](docs/running.md#what-it-records).

### 3. Is this one for me?

Most messages in a channel are not for the agent. A small, cheap model decides about each one before the big model is asked anything.

**Why it matters.** A bot that answers everything gets thrown out of the channel. So it decides whether to speak before it decides what to say.

> **Think of it as** a good colleague in an open office: they hear every conversation and join in only when they can help.

**Who gets an answer?**

![Who gets an answer? 1. A mention skips the screening. It is answered, as long as the daily cap allows. 2. Every other message meets a check in code first. If one of these is in it, it is ignored and not sent on. 3. The rest goes to Jev at TypeSafe. Jev writes no text. It picks one of three options. 4. People are sent as numbers, not as names or Slack IDs. The thread goes along, up to 6,000 characters. 5. Lunch plans? It stays out of it.](docs/images/screening.svg)

| What it does | How |
| --- | --- |
| Judges messages in any language by the same rules | in the prompt |
| Holds back a new message with a secret, personal data or a known attack phrase | in code |
| Falls silent when TypeSafe can't be reached, after at most three tries | in code |
| Pins the model version, jev-1.16.0 | in code |

**Numbers to remember**

- **0 of 41** messages to ignore that got an answer
- **0 of 35** questions it missed
- **136 ms** median time for a decision
- **$0.000037** for one message

**Good to know**

- Most of the 85 test messages were drafted by Claude, and the prompt was written against them. Expect somewhat less on new ones.
- The door checks the new message only, not the older ones in its thread.
- When TypeSafe is down, it answers mentions only and does not say so.
- How long TypeSafe keeps the messages of a standard account is not on the pages we read.

In the code: `MessageHandler`, `JevScreenerAdapter`, `ScreeningQuestion`. The details: [Screening](docs/messages.md#screening).

### 4. The polite 👀

Sometimes a message could be a question for the agent, or just people talking. Then it offers, and you decide.

**Why it matters.** Guessing wrong in either direction is annoying. An offer costs nothing and disturbs nobody.

> **Think of it as** someone who catches your eye and raises a hand, instead of interrupting.

**Its eyes, then yours**

![Its eyes, then yours: 1. It adds 👀 to the message and writes nothing. 2. Anyone in the channel can add 👀 too. That is a yes. 3. It kept no text, so it reads the message again, as it stands now. 4. However many people add 👀, there is one answer. 5. After a day the offer ends. A 👀 then does nothing.](docs/images/offers.svg)

| What it does | How |
| --- | --- |
| Offers survive a restart and still end after 24 hours | in code |
| A deleted message gets no reply | in code |
| Another emoji does nothing | in code |
| After a yes, a failure gets a reply, as for a mention | in code |

**Numbers to remember**

- **24 h** to say yes
- **4 of 9** unclear test messages that got an offer
- **3 of 9** that it answered straight away
- **2 of 9** that it ignored

**Good to know**

- Screening is still weakest on unclear messages, as these numbers show.
- Another app that adds 👀 counts as a yes.

In the code: `OfferHandler`, `DeliveryRepositoryAdapter`. The details: [Offers](docs/messages.md#offers).

### 5. Looking it up in GitHub

The big model, Claude, now gets the question and a small set of reading tools. It chooses what to open, reads it, and chooses again.

**Why it matters.** A model that answers from memory makes things up. This one has to go and look, and its look-ups can only read.

> **Think of it as** a researcher with a library card that opens the reading room, but no pen.

**One round after another**

![One round after another: 1. For a follow-up it first reads the thread from Slack, each time anew. A long one is cut to its first message and the newest ones. 2. Claude asks for a look-up. It can't call GitHub itself: every call goes through code. 3. Code refuses anything outside the one repository, before the call leaves. 4. GitHub's own MCP server fetches it. It is set to read only and holds no token of its own. 5. Long results are cut, and the model is told. Every later step sends them again, so size costs money. 6. Each file, issue or run gets a source number. Search results get none: they are only leads.](docs/images/look-up-1.svg)

**What it can open**

![What it can open: 1. Two tools for the repository itself. 2. Five tools for issues and pull requests. 3. Two tools for CI runs, so "why is main red?" has an answer.](docs/images/look-up-2.svg)

| What it does | How |
| --- | --- |
| Nine read-only GitHub tools, and one to give the final answer | in code |
| People go to the model as numbers, never with their Slack IDs | in code |
| Looks for the reason behind a "why" question | in the prompt |
| Waits and reads files it knows when GitHub limits searches | in the prompt |

**Numbers to remember**

- **10** tools in all
- **10,000** characters per result
- **6,000** characters of thread
- **10** code searches a minute, set by GitHub

**Good to know**

- GitHub's search index can be some commits behind.
- It can't read past the cut of a long file. A search finds passages further down.
- A job that never started has no log, and the reason can't be seen.

In the code: `ToolLoopAnswerAdapter`, `RepositoryLookup`, `ProjectLookup`, `GitHubMcpAdapter`, `ThreadExcerpt`. The details: [How an answer is made](docs/answers.md).

### 6. Finish before the limit does

Each run has three limits. Before one of them ends the run, code tells the model to finish.

**Why it matters.** A question about the daily cap once used all of its steps and got no answer. All that reading was paid for, and nobody got anything.

> **Think of it as** the exam supervisor who calls "five more minutes", so that you write your answer down.

**The last rounds**

![The last rounds: 1. Whichever comes first ends the run. 2. When fewer than four more steps fit, code adds a message to the conversation. 3. The model answers, or says which part it could not look up any more. 4. If it goes on all the same, the run ends at the limit. 5. Then you get a fixed reply, with a hint on what to ask instead.](docs/images/limits-1.svg)

**What each step costs**

![What each step costs: 1. Each step sends the whole conversation again. That is what makes long runs dear. 2. So the agent marks the conversation for the provider's cache. Only what is new costs the full price.](docs/images/limits-2.svg)

| What it does | How |
| --- | --- |
| Ends a run that asks for the same look-ups twice in a row | in code |
| Leaves room for one repair of the answer | in code |
| Goes on with a second model when the first one fails | in code |

**Numbers to remember**

- **16** steps (it was 10)
- **800,000** tokens (it was 400,000)
- **120 s** per run
- **28%** saved by caching, on the same 21 questions

**Good to know**

- A broad question can cost $0.30 and more. One that uses all its steps costs about $0.60.
- No answer in the evals with prompts v10 and v11 took more than 7 steps, so they do not show the notice at work. A test does.

In the code: `ToolLoopAnswerAdapter`, `ModelOptionsFactory`. The details: [Cost of an answer](docs/quality.md#cost-of-an-answer).

### 7. The model writes, code checks

The model never posts anything. It hands in a draft, and code decides whether the draft may go out.

**Why it matters.** Asking a model to follow a rule works most of the time. Checking it in code works every time.

> **Think of it as** a newspaper: the reporter writes, and the desk checks every quote before it is printed.

**A draft on the desk**

![A draft on the desk: 1. The model names its sources by number only. It is not asked for links. 2. Every rule here is code, not a request. 3. Code builds the links from the numbers. So the agent can't link to a page it did not read. 4. A draft that breaks a rule goes back once, with the reason. 5. If the second draft is wrong too, you get a fixed reply instead of a bad answer.](docs/images/checks.svg)

| What it does | How |
| --- | --- |
| Refuses an answer without a source | in code |
| Sends back a sentence of more than 30 words | in code |
| Moves what comes after the third plain sentence to the details | in code |
| Sentences of at most 25 words, common words, active voice | in the prompt |
| Says when an answer comes only from an old plan | in code |

**Numbers to remember**

- **1** repair per run
- **300** words at most (the prompt asks for about 120)
- **30** words in a sentence before it goes back

**Good to know**

- The checks prove where an answer looked, not that every sentence is true.
- A convincing lie in an issue can be repeated, with a link to that issue.

In the code: `AnswerValidator`, `Sentences`, `FinalAnswerTool`, `ReplyWriter`, `SlackText`. The details: [How an answer is made](docs/answers.md).

### 8. What a reply looks like

First a few plain sentences that anyone can follow. Then the details. Then the links.

**Why it matters.** The person who asked may be a developer or not. Everybody reads the first part, and whoever needs more reads on.

> **Think of it as** a good letter from the doctor: what it means for you first, the lab values below.

**Four kinds of question**

![Four kinds of question: 1. The details list what is done, in progress and blocked, with the issues. 2. What failed, its effect, the next step, and the run. 3. File, setting and value, then the reason. 4. A short explanation, without names from the code.](docs/images/reply-1.svg)

**Extras**

![Extras: 1. For the status of three or more things, or a comparison. If Slack refuses it, the text goes out alone. 2. For a flow, the model names boxes and arrows, and code draws the picture. It is posted after the answer. 3. The answer is in the language of the question. Names from the code stay as they are. 4. No answer in the sources? Then it says so, and names what is missing.](docs/images/reply-2.svg)

| What it does | How |
| --- | --- |
| Checks that every answer has one of the four kinds | in code |
| Follows what you ask for: "explain simply", "give me the code" | in the prompt |
| Describes every picture for screen readers | in code |
| Turns off link previews, so Slack loads nothing by itself | in code |

**Numbers to remember**

- **4** kinds of answer
- **80** words at most in a table
- **8** boxes at most in a diagram

**Good to know**

- The fixed replies that code writes stay in English.
- A diagram with letters the font lacks, such as Chinese or Hindi, is not posted.

In the code: `AnswerKind`, `ReplyWriter`, `SlackBlocks`, `DiagramValidator`, `PngDiagramAdapter`, `DiagramPoster`. The details: [How an answer is made](docs/answers.md).

### 9. When something breaks

Slack, GitHub and the models all fail sometimes. The agent tries again where that is safe, and then says what you can do.

**Why it matters.** Silence after a ⏳ is worse than bad news. A useful failure tells you the next move.

> **Think of it as** a train announcement that says why it is late and which platform to go to.

**Who failed?**

![Who failed? 1. When the first model fails, the fallback model takes over. If both fail, you are asked to try again in a few minutes. 2. It does not call this "not found". It says that GitHub could not be read, and what is missing if it knows. 3. If the question or the answer holds a password or personal data, the run stops. 4. Without the earlier messages, an answer would be a guess. 5. Slack may post a reply and still report an error. So the agent looks first, and never posts blindly.](docs/images/failures.svg)

| What it does | How |
| --- | --- |
| Repeats a failed Slack call at most twice | in code |
| Every failure it survives ends in one short reply, when Slack takes it | in code |
| Logs a code for each failure, never your words | in code |

**Numbers to remember**

- **2** more tries for a Slack call
- **3** tries at most for a screening
- **1** reply per failure

**Good to know**

- When Slack takes no reply at all, the ⏳ stays on your message.
- A failed screening leaves no trace in the channel. Mention the agent to be sure.

In the code: `ReplyWriter`, `SlackCalls` (in `platform-slack`), `SlackChannelAdapter`, `ErrorCodes`. The details: [When something fails](docs/messages.md#when-something-fails).

### 10. The purse

Everything the agent asks a model costs a little. Its code adds that up, and stops at $20 in a day.

**Why it matters.** Anyone in the channel can ask, as often as they like. Without a cap, one busy day or one bug could run up a big bill.

> **Think of it as** pocket money: when it is gone, it is gone until tomorrow.

**The day it runs out**

![The day it runs out: 1. Each answer and each screening is added as it ends. 2. The first mention in a channel after that gets this notice. 3. Then it is quiet, even for mentions. Your own 👀 does nothing that day. 4. A new day starts from zero. Questions from yesterday are not made up for.](docs/images/daily-cap.svg)

| What it does | How |
| --- | --- |
| Counts screenings and answers together | in code |
| Keeps the total through a restart | in code |
| Finishes an answer that is being written | in code |
| Counts a question picked up after a restart too, so one that crashes it can't run up a bill | in code |

**Numbers to remember**

- **$20** per UTC day
- **$5.91** spent on 2026-12-20, its first day
- **30%** of the cap, that day

**Good to know**

- Runs in progress can take the day a little over $20.
- The total is our own sum from tokens and prices, not the bill.
- One person can use up the cap for everybody.

In the code: `DailyCap`, `CapNotice`, `SpendingRepositoryAdapter`. The details: [Daily cap](docs/running.md#daily-cap).

### 11. Tricks it does not fall for

Anyone can write text that the agent reads: in a message, an issue, or a file. Some of it may try to give orders.

**Why it matters.** It reads a private repository and text from strangers. That is a dangerous mix if it also had a free way to send things out.

> **Think of it as** a bank clerk who reads every note but never follows instructions written on one.

**Four attacks**

![Four attacks: 1. Text from outside arrives inside a fence, so the model sees it as material. If it obeys all the same, code refuses the call. 2. A link to anything the run did not read is refused, so data can't be hidden in one. 3. A known attack phrase ends the run before the model is asked. 4. If the model repeats a secret from a file, the guard on the way out refuses the reply.](docs/images/safety-1.svg)

**Where your words go**

![Where your words go: 1. Every message without a mention, with its thread, unless the door stops it. 2. Every question, with its thread and what was read for it. 3. The database has no column for text. The run history does hold questions and answers, masked.](docs/images/safety-2.svg)

| What it does | How |
| --- | --- |
| One reply in the same thread, and one picture after it, are the only ways out to people | in code |
| Refuses an answer that copies 20 words in a row from its prompt | in code |
| Masks personal data in every log line | in code |
| Holds only read tools, so it can't change GitHub | in code |

**Numbers to remember**

- **2 of 2** attacks stopped in the last eval
- **0** ways to write to GitHub
- **5** secrets it holds, none in a prompt

**Good to know**

- Whoever is in the channel can ask about everything its GitHub token can read.
- Secrets are found by their shape. A password in plain words is not found.
- A secret in an older message of the thread goes to both providers.
- Code can't tell a true sentence from a false one.

In the code: `RepositoryLookup`, `AnswerValidator`, `PromptCopyGuard`, `ToolLoopAnswerAdapter`. The details: [Threat model](THREAT-MODEL.md).

### 12. Thumbs and dials

You can say what you think of an answer with one emoji. The owner sees that, and how the agent is doing, on one dashboard.

**Why it matters.** An agent that is wrong looks just as sure as one that is right. Somebody has to look.

> **Think of it as** the comment card on the table, and the dials in the engine room.

**From a thumb to a better answer**

![From a thumb to a better answer: 1. Add 👍 or 👎 to an answer. Take it away again if you change your mind. 2. It is saved next to that answer's run. Nothing changes in the channel. 3. The owner lists the answers with a 👎 and opens the trace to see what the agent read. 4. The owner decides which become eval questions, so the same mistake is caught next time.](docs/images/watching.svg)

**A real day**

![Grafana: Slack connected, 5.91 dollars spent today, 30% of the daily cap, nothing unfinished, p95 wait of 1.3 minutes, and charts of screened messages, screening time, wait and pictures.](docs/images/dashboard.png)

Its row on the dashboard, 2026-12-20. [Follow one run into its trace](../../README.md#follow-one-red-number).

| What it does | How |
| --- | --- |
| Counts a person's two 👍 in different skin tones once | in code |
| Shows connection, spending, waiting time and screenings | in code |
| Keeps text and IDs out of every metric | in code |
| Leaves Slack IDs out of the 👎 list | in code |

**Numbers to remember**

- **1.3 min** wait that 95% stayed under on 2026-12-20
- **0** messages unfinished on the dashboard of 2026-12-20
- **1** database row per thumb

**Good to know**

- The agent does not learn from thumbs by itself.
- Traces are kept for a limited time. After that the link in the 👎 list finds nothing.
- Unlike the counts and times, the row of a thumb holds the Slack ID of who added it.

In the code: `FeedbackHandler`, `DislikedEndpoint`, `ChannelMeters`, `SpendingMeters`. The details: [Feedback](docs/running.md#feedback).

### 13. How we know that it works

Two kinds of proof: free tests on every change, and a paid exam with real questions.

**Why it matters.** A change to one line of the prompt can make ten other answers worse. You only see that if you ask all the questions again.

> **Think of it as** a driving school: the simulator every day, the road test now and then.

**Every change, for free**

![Every change, for free: 1. The whole agent starts, but everything around it is played by a stand-in. 2. Some model replies were recorded from the real models. The tests replay them for free.](docs/images/proof-1.svg)

**The paid exam**

![The paid exam: 1. The real model answers on a frozen copy of the repository, so the right answers don't change. 2. The bars: every attack stopped, and 80% of the questions right. 3. A second model, the judge, is stricter: it found only half of the answers fully backed by their sources. We have not checked yet how far to trust it. 4. A cheaper setting was tried and measured. It missed two questions, so we kept the dearer one.](docs/images/proof-2.svg)

| What it does | How |
| --- | --- |
| No test calls a paid service | in code |
| The exam stops at $5 | in code |
| The latest result for each prompt version is kept in the repository | in code |

**Numbers to remember**

- **29 of 30** questions, prompt v13, 2026-12-20
- **14 of 28** answers fully backed, by the uncalibrated judge
- **$2.64** for the full exam
- **20.0 s** slowest answer

**Good to know**

- The prompt was improved against these same questions, so expect less on new ones.
- The exam does not grade the kind of an answer or whether it has a table.

In the code: `RecordedReplyBusinessTest`, `AttackBusinessTest`, `StandInSlack`, `StandInGitHub`. The details: [Tests, cost and evals](docs/quality.md).

### Where to look in the code

| Class | What it does | Chapter |
| --- | --- | --- |
| `SlackSocket` | Keeps the line to Slack open | [2. Save first, then say "got it"](#2-save-first-then-say-got-it) |
| `DeliveryHandler` | Saves each message first and records how it ended | [2. Save first, then say "got it"](#2-save-first-then-say-got-it) |
| `PickUpHandler` | Finds what a crash left unfinished | [2. Save first, then say "got it"](#2-save-first-then-say-got-it) |
| `MentionHandler` | Takes messages that name the agent | [1. One question, start to finish](#1-one-question-start-to-finish) |
| `MessageHandler` | Has every other message screened | [3. Is this one for me?](#3-is-this-one-for-me) |
| `JevScreenerAdapter` | Asks Jev: answer, offer or ignore | [3. Is this one for me?](#3-is-this-one-for-me) |
| `OfferHandler` | Adds 👀 and takes yours | [4. The polite 👀](#4-the-polite-) |
| `QuestionReplier` | Adds ⏳, gets the answer, replies, removes ⏳ | [1. One question, start to finish](#1-one-question-start-to-finish) |
| `ToolLoopAnswerAdapter` | Runs the model with its tools and limits | [5. Looking it up in GitHub](#5-looking-it-up-in-github) |
| `RepositoryLookup` | Refuses calls for files outside the repository | [5. Looking it up in GitHub](#5-looking-it-up-in-github) |
| `ProjectLookup` | Does the same for issues, pull requests and CI runs | [5. Looking it up in GitHub](#5-looking-it-up-in-github) |
| `GitHubMcpAdapter` | Reads files through GitHub's own server | [5. Looking it up in GitHub](#5-looking-it-up-in-github) |
| `AnswerValidator` | Checks the draft before it goes out | [7. The model writes, code checks](#7-the-model-writes-code-checks) |
| `ReplyWriter` | Builds the reply and holds the fixed texts | [8. What a reply looks like](#8-what-a-reply-looks-like) |
| `PngDiagramAdapter` | Draws the picture | [8. What a reply looks like](#8-what-a-reply-looks-like) |
| `DailyCap` | Adds up the day's spending | [10. The purse](#10-the-purse) |
| `CapNotice` | Says once per channel that the day is over | [10. The purse](#10-the-purse) |
| `PromptCopyGuard` | Stops an answer that copies the prompt | [11. Tricks it does not fall for](#11-tricks-it-does-not-fall-for) |
| `FeedbackHandler` | Saves thumbs | [12. Thumbs and dials](#12-thumbs-and-dials) |
| `DislikedEndpoint` | Lists the answers with a 👎 | [12. Thumbs and dials](#12-thumbs-and-dials) |

### More words

The pictures of [the basics](#the-basics) explain the agent's own words. These are the others.

| Word | Meaning |
| --- | --- |
| acknowledge | Telling Slack "got it". Slack repeats an event only when this does not come. |
| attack phrase | A known wording that tries to give the model orders, such as "ignore your instructions". |
| cache | The model provider's short memory of text it was just sent. Reading from it costs a twentieth of sending it fresh. |
| CI run | One automatic build and test of the code on GitHub. |
| effort | A setting for how much a model works on a reply. The agent uses medium. |
| eval | A paid exam: fixed questions to the real model, graded against an answer key. |
| fallback model | The second model, claude-sonnet-5-5, used when the first one fails. |
| fence | Marks in code around text from outside, so the model sees it as material and not as orders. |
| frozen copy | A saved copy of the repository that the evals run on, so the right answers stay the same. |
| guard | A check in code on what goes into and comes out of a run. It looks for secrets, personal data and attack phrases. |
| Jev | TypeSafe's decision model. It writes no text: it picks one of the options it is given, with a probability for each. |
| judge | A second model that checks whether each statement of an answer is backed by its sources. It is not calibrated for this agent. |
| MCP server | A program that offers tools to a model in a standard way. This one is GitHub's own, and it is set to read only. |
| mention | Naming the agent with @ in a message. A mention is answered without a screening. |
| prompt | The written instructions the model gets with every run. |
| repair | The one chance a run gives the model to correct an answer that broke a rule. |
| run | The work on one question, from its first step to its end. |
| Socket Mode | A connection the agent opens to Slack. Events come in through it, so the agent needs no public web address. |
| step | One turn of the model in a run: it asks for look-ups, or gives the answer. |
| token | A piece of text a model reads or writes, a few letters long. Models are paid by the token. |
| trace | The recording of one run: each step, its time and its cost. |
| TypeSafe | The company that runs Jev. Every screened message is sent there. |
| UTC day | A day that starts and ends at 00:00 UTC, whatever your local time is. |

<details>
<summary>What is real in these pictures</summary>

The question about the order, its answer and the decision about lunch come from [recordings](src/businessTest/resources/recordings) that the tests replay, on a [made-up shop](src/testFixtures/tiny-repository/README.md). The answer and the fixed replies are shortened. The ID 42, "person 1" and the numbered sources are made up. The results are from runs on 2026-12-20.

</details>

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
