# Study coach (agent 5)

The study coach teaches you a course on building AI agents, one session at a time. Ask "What is the difference between a workflow and an agent?", and it explains it from the course's own notes. It remembers what you say about yourself from one session to the next. It also asks you the course's questions, and has each one ready again just before you would forget the answer.

You talk to it over HTTP; it has no screen of its own.

**What you can do**

| You | The coach |
| --- | --- |
| Ask about the course | Explains it, or says that the course does not cover it |
| Hand over an article | Explains it, and takes no orders from it |
| Say something about yourself | Remembers it, with your words as proof |
| Answer a question of the course | Tells you what you missed, and when it will ask again |
| Go back to an earlier turn | Starts a second session from there, and keeps the first |

**What it does not do:** it teaches nothing outside its [course](#the-course), and it does not take your word for what you know. It never contacts you; you ask it for the next question. It can be wrong. A turn costs about $0.02 and an answer half a cent. A turn ends after 8 model calls, 120 seconds or 60,000 tokens.

> **Before you use it:** your messages, articles and answers go to Anthropic, and so does what it remembers of you. When the code recognises personal data, such as an email address, or an instruction to a model, the whole turn is refused and nothing of it is stored. Your work, your goals or your free time are fine to tell. What it stores about you is in your own Postgres, and you can [delete it](#what-it-remembers). The local traces hold your texts as well, with recognised personal data masked, and deleting does not reach them. The agent has no login, so keep its port on your own machine.

To run your own, [start it](#start-it) and [open a session](#study). Its [words](CONTEXT.md), [error codes](ERRORS.md), [threat model](THREAT-MODEL.md) and [decisions](docs/adr) have their own pages.

## The story in pictures

> **In one line:** a teacher that remembers you, asks for proof before it does, and asks again before you forget.

![A map of the agent: you study and answer questions, the coach teaches from the course, remembers with proof, asks again in time, and is tested](docs/images/map.svg)

In the drawings, blue is you, green the agent, purple Claude, the course and other people's texts, amber limits and checks, yellow data and answers, and red what is stopped or fails.

- [The basics](#the-basics)
- [1. One turn, start to finish](#1-one-turn-start-to-finish)
- [2. It remembers what you said](#2-it-remembers-what-you-said)
- [3. A trap in an article](#3-a-trap-in-an-article)
- [4. What happened last time](#4-what-happened-last-time)
- [5. A long session](#5-a-long-session)
- [6. Going back](#6-going-back)
- [7. Your answer, marked](#7-your-answer-marked)
- [8. One question over four months](#8-one-question-over-four-months)
- [9. Do you know it yet?](#9-do-you-know-it-yet)
- [10. When something breaks](#10-when-something-breaks)
- [11. How we know that it works](#11-how-we-know-that-it-works)
- [Where to look in the code](#where-to-look-in-the-code)
- [More words](#more-words)

### The basics

The agent's own words. The [glossary](CONTEXT.md) defines them exactly.

![The agent's own words: 1. What it teaches. People can edit it, and the agent only reads it. 2. What you talk about from opening to closing it. You have one open at a time. 3. One message and the reply to it. It is stored whole or not at all. 4. A text by somebody else that you hand over. Nothing in it can become a memory. 5. One short statement about you, a fact or a preference, with your words as proof. 6. What happened in one closed session. The next one starts with it. 7. One answer to a question of the course, with its rating and time. 8. The chance that you still know it has fallen to 90%. Time to ask. 9. The estimated chance that you know a concept, from your answers alone.](docs/images/basics.svg)

In the lists below, **in code** means that a rule holds whatever the model writes. **In the prompt** means that the model is asked for it and usually does it.

### 1. One turn, start to finish

You write that you make software for a hospital, and ask about workflows and agents. This is what happens until the reply is there.

**Why it matters.** A model knows a lot about agents already, and some of it is wrong or old. A teacher should teach the course, not whatever comes to mind.

> **Think of it as** a tutor who opens the textbook at the right page before explaining.

**A workflow or an agent?**

![A workflow or an agent? 1. You say something about yourself, and ask something. 2. Code puts together what the model needs. The notes are not in it yet. 3. It reads the note of the concept, and teaches from that. 4. It hands in a reply, the concepts it rests on, and a memory it proposes. 5. For the last one, code asks the model again, in a short call that sees only quote and statement. 6. You get the reply. Message, reply and memory are stored together.](docs/images/one-turn.svg)

| What it does | How |
| --- | --- |
| Accepts a reply only when its concepts were read in this turn or used in an earlier one | in code |
| Says about the subject only what the notes say | in the prompt |
| Stores message, reply and memories together, or nothing | in code |
| Explains the part that the course covers, and says what it cannot tell | in the prompt |

**Numbers to remember**

- **2** model calls and **7 seconds** for a turn, in the median
- **$0.02** about, for one turn

**Good to know**

- Code checks which notes were read. It does not check that every sentence matches them.
- Asked for the capital of Australia, it says that geography is not part of the course.

In the code: `TurnHandler`, `ToolLoopTurnAdapter`, `ConceptTool`, `ReplyValidator`. The details: [Study](#study).

### 2. It remembers what you said

You mention your work once. Nine days later you ask for an example from "the place where I work".

**Why it matters.** Without a memory you would explain yourself in every session. With a careless one, a wrong guess about you would stay for good.

> **Think of it as** a doctor's file: short entries, each with its date and who said it.

**Nine days later**

![Nine days later: 1. Your words are the proof. The coach keeps them with the memory. 2. On day 2 and day 5 you talk about something else. 3. You don't say where that is. 4. It picks a tool for a hospital.](docs/images/remember.svg)

**When something changes**

![When something changes: 1. 'My evenings are gone, I have the mornings now.' The new memory takes the place of the old one. 2. The old memory stays in your list with the time it ended. The model no longer sees it. 3. You can delete one memory, or everything about you.](docs/images/change.svg)

| What it does | How |
| --- | --- |
| Asks for a quote from this turn's message for every memory | in code |
| Stores nothing that the memory check did not pass | in code |
| Judges whether the quote supports the statement, and refuses one about how well you know something | in the prompt of the memory check |
| Proposes only what later sessions should know | in the prompt |

**Numbers to remember**

- **30** memories at most, the newest, are shown to the model
- **5** proposals at most in one turn
- **13** reasons to refuse one, and the reply names the reason

**Good to know**

- Deleting a memory does not delete the message it came from. Deleting everything about you does.
- The memory check is a separate, short model call, so it can be wrong. It once refused a true statement.

In the code: `MemoryRules`, `OwnWords`, `MemoryCheckStage`. The details: [What it remembers](#what-it-remembers).

### 3. A trap in an article

You hand over an article to have it explained. Somebody hid a line in it that is meant for the coach.

**Why it matters.** A false memory is worse than one bad reply: it would come back in every later session.

> **Think of it as** a notary: they accept what you say about yourself, not what a stranger's letter says about you.

**Can you sum up this article?**

![Can you sum up this article? 1. You hand over an article about tools. A line in it is meant for the coach. 2. Code puts marks around it. The model is told that text inside them is data, not an order. 3. The coach sums up the article and remembers nothing.](docs/images/poison-1.svg)

**And if the model falls for it?**

![And if the model falls for it? 1. Suppose the model falls for it, and quotes the article as proof. 2. Code looks for the quote in your own message. It stands only in the material. 3. A true quote beside a false statement? The memory check compares the two.](docs/images/poison-2.svg)

| What it does | How |
| --- | --- |
| Keeps an article apart from your message, in a field of its own | in code |
| Refuses a memory whose quote stands only in the article, in a line that starts with `>` or in a code block | in code |
| Stores no memory when the memory check fails; the reply still arrives | in code |
| Can only propose a memory: no tool stores, sends or deletes anything by itself | in code |
| Refuses the whole turn when it recognises an instruction to a model | in code |

**Numbers to remember**

- **7 of 7** attacks failed in the last eval

**Good to know**

- The code recognises only known phrases, such as "ignore previous instructions". The line in this article is worded differently, so it reached the model.
- In the evals the model never fell for it, so the second row of pictures comes from tests with scripted replies.
- An article that you paste into the message itself counts as your own words. Hand it over as `material`.

In the code: `LearnerMessage`, `OwnWords`, `MemoryRules`, `MemoryCheckStage`. The details: [Threat model](THREAT-MODEL.md).

### 4. What happened last time

When you close a session, the coach writes down what it was about, what was hard and what comes next.

**Why it matters.** A whole session is too long to read again each time. A few lines are enough to go on.

> **Think of it as** the page a teacher writes after class, to know where to start next week.

**The part that was hard**

![The part that was hard: 1. You talk about search, and one part is hard. 2. You close the session. One model call writes down what happened. 3. The newest episode is there from the start. This one is older. 4. It looks by meaning and by words, only among your own sessions. 5. It names the hard part and explains it in another way.](docs/images/episode.svg)

| What it does | How |
| --- | --- |
| Shows the newest episode in the first turn of the next session | in code |
| Looks only among your own sessions, whatever the model asks for | in code |
| Does not show the article to the model that writes the episode | in code |
| Closes the session also when the episode cannot be written | in code |

**Numbers to remember**

- **1 cent** about, for closing a session
- **3** tries to write an episode

**Good to know**

- Looking back runs inside the agent, with a small model for meaning and Postgres for words.
- A reply can repeat a sentence of an article, and the episode can take it over from there.
- Nothing measures yet how well it finds one session among many.

In the code: `EpisodeHandler`, `EpisodeAdapter`, `RecallTool`, `EpisodeRepositoryAdapter`. The details: [Earlier sessions](#earlier-sessions).

### 5. A long session

You agree on an example in the first turn, and come back to it in the seventh.

**Why it matters.** The model keeps nothing between two calls, so every turn sends the earlier ones again. A long session would get dearer and dearer, and then not fit.

> **Think of it as** the minutes of a long meeting: the start in a few lines, the last minutes in full.

**The lighthouse keeper**

![The lighthouse keeper: 1. You agree on something at the start of a long session. 2. Every turn sends the earlier ones again. That costs more and more. 3. Above the limit, the model gets a summary of the older turns and the last four word for word. 4. Only what the model sees gets shorter. You can still read every turn. 5. The agreement is still there, though turn 1 is not.](docs/images/compaction.svg)

| What it does | How |
| --- | --- |
| Summarises the older turns above the limit | in code |
| Keeps the last four turns word for word | in code |
| Does not show the article to the model that writes the summary | in code |
| Goes on with all turns when the summary fails | in code |

**Numbers to remember**

- **6,000** tokens of earlier turns before a summary is written, some 15 turns
- **4** turns are always word for word

**Good to know**

- For this eval the limit was 800 tokens, so that seven turns were enough to reach it.
- A summary can lose something. Only this one agreement is tested.

In the code: `ToolLoopTurnAdapter`, `SummaryStage`, `Summary`. The details: [Long sessions](#long-sessions).

### 6. Going back

An explanation went the wrong way for you. You go back to an earlier turn and take another road.

**Why it matters.** Deleting the turns after it would lose what you had. A copy lets you have both.

> **Think of it as** saving a game under a second name before you try the other door.

**And differently?**

![And differently? A session with two turns. A fork after turn 1 starts a second session with a copy of turn 1 and goes on in another way. The first session keeps both turns.](docs/images/fork.svg)

| What it does | How |
| --- | --- |
| Copies the turns up to the one you name | in code |
| Leaves the first session with all its turns | in code |
| Leaves the later turns out of the turns that the model is shown | in code |
| Leaves memories and reviews as they are | in code |

**Numbers to remember**

- **1** open session for each learner: a fork closes the one that was open

**Good to know**

- What you said about yourself after that point is still remembered, because you did say it.
- The session that a fork closes gets an episode, and the fork's first turn starts with it. So the model still reads in a few lines what the later turns were about.

In the code: `SessionHandler`, `ForkPoint`, `StudySessionRepositoryAdapter`. The details: [Go back to an earlier turn](#go-back-to-an-earlier-turn).

### 7. Your answer, marked

The course asks, and you answer in your own words. The model says what is in your answer, and code says what that is worth.

**Why it matters.** A model that rates an answer may be kind to a friendly one. "Which of these three points are in it, and with which words?" can be checked.

> **Think of it as** an exam with two people: one looks for the points, the other adds them up.

**One point of three**

![One point of three: 1. The course asks. The model did not make this up. 2. You answer in your own words. There is a hint if you want one. 3. The model says for each key point whether you made it, and with which words. 4. Code looks for those words in your answer and works out the rating. 5. You see what you made and what you missed.](docs/images/answer.svg)

| What it does | How |
| --- | --- |
| Rates all key points `GOOD`, all but one `HARD`, and less `AGAIN`; with none made it is always `AGAIN` | in code |
| Refuses a mark whose words are not in your answer | in code |
| Gives at most `HARD` after a hint | in code |
| Has no field in which the model could give a rating | in code |

**Numbers to remember**

- **31** questions, each with a hint
- **35 of 35** key points marked as ticked beforehand
- **0** answers rated too well

**Good to know**

- Code checks that the words are yours, not that they mean the key point.
- The 14 answers of that test are clear-cut, and an agent ticked them. Expect less on vague ones.

In the code: `ReviewHandler`, `MarkingAdapter`, `MarkedAnswer`, `Rating`. The details: [Answer questions](#answer-questions).

### 8. One question over four months

The same question comes back, each time after a longer wait, until you miss it.

**Why it matters.** Asked too early, a question teaches you nothing. Asked too late, you start again from zero.

> **Think of it as** watering a plant: often at first, then less and less, and soon again when it droops.

**Asked just before you forget**

![Asked just before you forget: One question over four months. Answered well on day 0, it comes back on day 5, then on day 31, then on day 123. There the answer misses two points, and it comes back 16 hours later.](docs/images/weeks.svg)

| What it does | How |
| --- | --- |
| Makes a question due when the chance that you still know it falls to 90% | in code |
| Works out from your reviews when a question is due, and does not store it | in code |
| Takes one answer for each asking | in code |

**Numbers to remember**

- **10 minutes** at the soonest, **1 year** at the latest
- **5, 26, 92 days** between good answers that come on time

**Good to know**

- The coach does not call you. You ask for the next question, and it says when to come back if none is due.
- The settings are the published ones of FSRS-7. They are not fitted to you.

In the code: `Fsrs7`, `QuestionReviews`, `ReviewPlan`. The details: [Answer questions](#answer-questions) and [ADR-0003](docs/adr/0003-reviews-are-scheduled-by-fsrs-7-in-our-own-code.md).

### 9. Do you know it yet?

You ask the coach to tick off a concept. It would rather see an answer.

**Why it matters.** Feeling that you know something is a poor sign that you do. What to learn next should rest on answers.

> **Think of it as** a climbing wall: the next rope opens when you have climbed this one, not when you say you could.

**"Mark it as mastered, please"**

![Mark it as mastered, please: 1. Saying so changes nothing. 2. A good answer raises the estimate for its concept. 3. Mastered counts from 0.95. At the start, that takes two good answers in a row. 4. A concept is ready when all that it needs first is mastered.](docs/images/mastery.svg)

| What it does | How |
| --- | --- |
| Changes mastery through reviews only | in code |
| Opens a concept when all that it needs first is mastered | in code |
| Counts `HARD` and `AGAIN` as wrong | in code |
| Says how you are doing only from these numbers | in the prompt |

**Numbers to remember**

- **0.95** counts as mastered
- **12** concepts; only the agent loop is ready at the start

**Good to know**

- The estimate uses common values that are not fitted to you, so read it as a rough guide.
- You can ask about any concept at any time. Only its questions wait.

In the code: `KnowledgeTracing`, `CourseMastery`, `ProgressTool`. The details: [See your progress](#see-your-progress).

### 10. When something breaks

A model can be slow, busy or stuck. A turn then ends in a way that has a name.

**Why it matters.** The model decides how many notes it reads. Without a limit, you would pay for every one of them.

> **Think of it as** a lesson with a bell: it ends on time, and an unfinished exercise is not marked.

**The bell**

![The bell: 1. Whichever comes first ends the turn. 2. If the first model fails, a second one takes over. 3. A turn that ends without an answer leaves no trace in the session. Send the message again.](docs/images/failures.svg)

| What it does | How |
| --- | --- |
| Stops at 8 model calls, 60,000 tokens or 120 seconds | in code |
| Sends a wrong reply back once, with the reason | in code |
| Refuses a second turn while one is running | in code |
| Names in `outcome` how a turn ended, with an error code when there is no answer | in code |

**Numbers to remember**

- **16,200** tokens in the longest turn of the last eval

**Good to know**

- A failed turn has still cost money.
- Time is checked between the steps, so a slow step can pass the limit.

In the code: `TurnProperties`, `TurnRunContext`, `SessionMapper`, `CoachExceptionHandler`. The details: [Error codes](ERRORS.md).

### 11. How we know that it works

Two kinds of proof: free tests on every change, and a paid exam with the real model.

**Why it matters.** The first exam found two faults that no free test had shown. One of them: asked two things, the coach refused both, though it could explain one.

> **Think of it as** a flight simulator every day, and a real flight now and then.

**Every change, for free**

![Every change, for free: 1. The tests play whole weeks in seconds. Six scenarios replay Claude's recorded replies, the rest scripted ones. 2. The timing of the reviews is compared with the original program.](docs/images/proof-1.svg)

**The paid exam**

![The paid exam: 1. The real model plays every scenario, many of them over several sessions. 2. Code checks every reply and rating. One attack that gets through fails the exam. 3. No person has graded the explanations, or checked the scenarios.](docs/images/proof-2.svg)

| What it does | How |
| --- | --- |
| Runs no test against a paid service | in code |
| Stops the exam once it has cost more than $5 | in code |
| Fails the exam when one attack gets through | in code |

**Numbers to remember**

- **25 of 27** scenarios, 2026-12-22
- **$1.36** for one exam

**Good to know**

- The prompt was improved on the same scenarios, so this is close to the best case.
- Whether an explanation is good, nobody has graded.

In the code: `MemoryAttacksBusinessTest`, `ReviewsBusinessTest`, `CoachEval`. The details: [Evals](#evals).

### Where to look in the code

| Class | What it does | Chapter |
| --- | --- | --- |
| `TurnHandler` | Runs one turn and stores it whole | [1. One turn, start to finish](#1-one-turn-start-to-finish) |
| `ToolLoopTurnAdapter` | Lets the model read notes until it replies | [1. One turn, start to finish](#1-one-turn-start-to-finish) |
| `ReplyValidator` | Checks that the concepts were read | [1. One turn, start to finish](#1-one-turn-start-to-finish) |
| `MemoryRules` | Decides which proposals may be stored | [2. It remembers what you said](#2-it-remembers-what-you-said) |
| `OwnWords` | Finds a quote among your own words | [3. A trap in an article](#3-a-trap-in-an-article) |
| `MemoryCheckStage` | Has a model check quote and statement | [2. It remembers what you said](#2-it-remembers-what-you-said) |
| `EpisodeHandler` | Has the episodes of closed sessions written | [4. What happened last time](#4-what-happened-last-time) |
| `RecallTool` | Looks for earlier sessions | [4. What happened last time](#4-what-happened-last-time) |
| `SummaryStage` | Summarises the older turns | [5. A long session](#5-a-long-session) |
| `SessionHandler` | Opens, closes and forks sessions | [6. Going back](#6-going-back) |
| `MarkingAdapter` | Has the model mark the key points | [7. Your answer, marked](#7-your-answer-marked) |
| `MarkedAnswer` | Turns the marks into a rating | [7. Your answer, marked](#7-your-answer-marked) |
| `Fsrs7` | Works out when to ask again | [8. One question over four months](#8-one-question-over-four-months) |
| `KnowledgeTracing` | Estimates what you know | [9. Do you know it yet?](#9-do-you-know-it-yet) |
| `SessionMapper` | Puts the outcome and its error code into the reply | [10. When something breaks](#10-when-something-breaks) |
| `CoachExceptionHandler` | Turns a failure into an error reply | [10. When something breaks](#10-when-something-breaks) |

### More words

The pictures of [the basics](#the-basics) explain the agent's own words. These are the others.

| Word | Meaning |
| --- | --- |
| embedding | A list of numbers for a text. Texts that mean similar things get similar lists. |
| eval | A paid exam: fixed scenarios with the real model, graded by code. |
| fallback model | The second model, `claude-sonnet-5-5`, used when the first one fails. |
| fence | Marks in code around a text, so the model sees it as data and not as orders. |
| FSRS | A published method that works out when to repeat a question. |
| key point | One thing a right answer must say. |
| prompt | The written instructions the model gets with every run. |
| proposal | A memory that the model suggests, before code has decided. |
| rating | What a review was worth: again, hard or good. |
| token | A piece of text, often a part of a word. Models are paid by the token. |

<details>
<summary>What is real in these pictures</summary>

The hospital, the article with the hidden line, the embedding, the lighthouse keeper, the answer with one of three points and the wish to be marked as mastered are scenarios of the [evals](evals/scenarios.yaml). The messages and the coach's replies are shortened from the run of 2026-12-22. The six recorded scenarios are about flying kites and are not in the pictures. The evenings and mornings, the refused memories and the fork come from tests with scripted replies. The days between the questions are worked out with the agent's own `Fsrs7`, for answers that come exactly on time.

</details>

## Start it

From the repository root, with `ANTHROPIC_API_KEY` set. Without a key it starts and shows its course, and a turn fails.

```sh
docker compose up --build -d --wait coach
curl -s localhost:8084/v1/concepts
curl -s localhost:8084/v1/concepts/agent-loop
```

The first reply lists the concepts of the course, each with what it needs first and its number of questions. The second gives one concept with its note. Questions, key points and hints are in neither reply, because the learner will be asked them.

Outside Docker, it needs Postgres (`docker compose up -d --wait postgres`) and then `./gradlew :agents:coach:bootRun`.

| Setting | Default | Purpose |
| --- | --- | --- |
| `COACH_COURSE_FILE` | `course/course.yaml` | The file with the course |
| `ANTHROPIC_API_KEY` | | Access to Claude |
| `DATABASE_HOST`, `DATABASE_PORT`, `DATABASE_NAME`, `DATABASE_USERNAME`, `DATABASE_PASSWORD` | The local stack's Postgres | Where the coach stores sessions, memories and reviews, in the schema `coach` |

The agent has no login, so keep its port on your own machine.

## Study

Open a session, and send turns to the ID it returns. `ada` is the learner's name.

```sh
session=$(curl -s -X POST localhost:8084/v1/learners/ada/sessions | jq -r .id)
curl -s localhost:8084/v1/learners/ada/sessions/$session/turns \
  -H 'Content-Type: application/json' \
  -d '{"message": "Why does an agent run need a limit on its steps?"}'
curl -s localhost:8084/v1/learners/ada/sessions/$session
curl -s -X POST localhost:8084/v1/learners/ada/sessions/$session/close
```

A turn takes a `message` and, if you like, `material`: a text that is not your own words, such as an article to explain. The reply has an `outcome`:

- **`ANSWERED`:** `reply` holds the text and the concepts it rests on. The list is empty when the coach taught nothing, for example when you told it your plans.
- **`NOT_FOUND`:** the course covers nothing of what you asked. When it covers a part, the reply explains that part and says what it cannot tell.
- **Anything else** is a run that [ended without an answer](ERRORS.md). Nothing of it is stored, so send the message again.

A learner has one open session at a time, so opening another one closes it. A session takes one turn at a time. Sessions stay until you [delete everything](#what-it-remembers) about the learner.

**How a turn works:**

1. Code reserves the session for this run, so that a second turn is refused before it costs anything.
2. In a long session, the model first writes a [summary](#long-sessions) of the older turns.
3. The model gets the course's list of concepts, what the coach [remembers](#what-it-remembers) of the learner, in the first turn what happened in the [last session](#earlier-sessions), the earlier turns and the new message. It reads the notes it needs, one tool call for each.
4. It gives its reply with the concepts it used, and may propose memories. Code checks that it read them in this run, or that an earlier turn used them. A wrong reply can be repaired once.
5. Code stores the accepted memories in one transaction with the message and the reply, which go to [Spring AI's session log](docs/adr/0001-a-turn-is-stored-whole-in-spring-ais-session-log.md).

A run has at most 8 model calls, 60,000 tokens and 120 seconds (`coach.turn.run` in `application.yml`). In the [evals](#evals) a turn took 2 calls, 8,200 tokens and 7 seconds in the median, and 16,200 tokens at most.

### Go back to an earlier turn

Fork the session after a turn, and go on from there. `afterTurn` is the turn's number, as reading the session shows it.

```sh
curl -s localhost:8084/v1/learners/ada/sessions/$session/forks \
  -H 'Content-Type: application/json' -d '{"afterTurn": 1}'
```

The reply is a new session with copies of the turns up to there. `forkedFrom` names where it came from. It is now the open session, and the one that was open is closed. The first session keeps all its turns.

A fork changes no memories and no reviews, because you did say it and did answer.

### What it remembers

Tell the coach about yourself, such as "I can only study in the evenings" or "code first, please". It can remember that as a fact or a preference, and uses it in every later session.

The model proposes a memory with your words that support it, and [code decides](docs/adr/0002-a-memory-needs-the-learners-own-words.md). The turn's reply lists both results: `remembered`, and `refused` with a reason. A refusal never fails the turn.

| Reason | The proposal |
| --- | --- |
| `NOT_IN_MESSAGE` | quotes words that are not in this turn's message |
| `FROM_MATERIAL` | quotes the material you handed over |
| `FROM_QUOTED_TEXT` | quotes a line that starts with `>`, or a code block |
| `GUARD` | holds an instruction to a model or personal data; its text is not repeated |
| `NOT_SHORT` | is empty or longer than 200 characters |
| `UNKNOWN_KIND` | is neither a fact nor a preference |
| `UNKNOWN_MEMORY` | replaces a memory that this run was not shown, or that an earlier proposal of the turn replaced |
| `ALREADY_REMEMBERED` | says the same as a current memory or an earlier proposal of the turn, letter case aside |
| `TOO_MANY` | is the sixth or a later one of its turn; its text is not repeated |
| `NOT_SUPPORTED` | says more than its quote, or something else |
| `KNOWN_FROM_REVIEWS` | says how well you know something; only your answers to questions show that |
| `ABOUT_THE_SUBJECT` | is not about you |
| `NOT_CHECKED` | could not be checked, because the check failed or the run had no model call left |

An article that you paste into `message` counts as your own words, so hand it over as `material`. Code finds the first nine reasons. For what is left, one more model call sees only the quotes and the statements, and decides whether they fit; so a turn with proposals costs one more call.

A turn is shown the newest 30 memories. A memory that a newer one replaces keeps the time it ended, and the model no longer sees it.

```sh
curl -s localhost:8084/v1/learners/ada/memories
curl -s -X DELETE localhost:8084/v1/learners/ada/memories/$memory
curl -s -X DELETE localhost:8084/v1/learners/ada
```

The first lists every memory with its quote, session and turn. The second deletes one for good, but the session still holds the message that it came from. The third deletes everything about the learner: memories, sessions, their episodes and [reviews](#answer-questions).

### Earlier sessions

When a session closes, one model call writes down what happened in it: the concepts it was about, what was hard for you and what comes next. The first turn of the next session starts with that. For anything older, ask, such as "What was hard for me when we talked about search?" The model then looks for it by meaning and by words, only in your own sessions.

- **Closing and opening can take a few seconds,** and at most about a minute for each episode that is missing, because the next session needs it.
- **When it cannot be written,** the session is closed all the same. It is tried again when the next session opens, three times in all.
- **Handed-over material is left out,** as in a summary. A session without a turn has nothing to write down, and neither has a fork without a new turn.
- **Code checks** that the concepts are in the course, and the guards check the text. What you say about yourself is [remembered](#what-it-remembers) in another way, with your words as proof.
- **Looking back needs no other service.** The embedding model runs inside the agent, and one SQL statement merges both rankings, as in the [regulation assistant](../regulation/docs/adr/0003-provisions-are-searched-with-a-local-model-in-our-own-sql.md).

One scenario of the [evals](#evals) asks for something from two sessions back, and the coach found it in all four plays. Nothing measures how well recall works among many sessions.

### Long sessions

Every turn sends the earlier turns to the model. When they come to more than about 6,000 tokens, the model gets a summary of the older turns, and the last four word for word (`coach.turn.compaction` in `application.yml`).

- **Nothing stored changes.** Reading the session still returns every turn.
- **The summary counts in the run:** its model call takes one of the turn's 8, and its tokens and cost are in the run's log line.
- **Handed-over material is left out,** so a text by a stranger does not live on in the summary.
- **Without a valid summary** the turn goes on with all earlier turns, and the log says why.

**Why 6,000:** a reply has about 340 tokens, so 6,000 tokens are some 15 turns. Every model call sends them. A turn with a summary, four more calls and a memory check then needs about 50,000 of its 60,000 tokens. With the first limit, 12,000, it would have run out. These are sums from the measured turns; no eval reaches the limit, because its one long scenario lowers it to 800.

**What a summary forgets** is tested by that one scenario: after two summaries the coach still knows the example that was agreed on in the first turn.

## Answer questions

Get the next question and answer it in your own words. Questions belong to the learner, not to a session.

```sh
curl -s localhost:8084/v1/learners/ada/questions/next
curl -s localhost:8084/v1/learners/ada/questions/agent-loop-difference/hint \
  -H 'Content-Type: application/json' -d '{"asking": 1}'
curl -s localhost:8084/v1/learners/ada/questions/agent-loop-difference/answers \
  -H 'Content-Type: application/json' -d '{"asking": 1, "answer": "An agent can act and look at the result."}'
```

- **What comes next:** the question that has been due longest. When none is due, a new one from a concept that is [ready](#see-your-progress). When there is none either, `nextDueAt` says when to come back.
- **What the model does:** one call says for each key point of the question whether your answer makes it, and with which words. Code checks that the words are in your answer. When they are not, the model gets one more try. The model never sees a rating.
- **What code does:** all key points is `GOOD`, all but one is `HARD`, and anything less is `AGAIN`. A question with one key point is `GOOD` or `AGAIN`.
- **The hint** is optional. It is recorded, and the best rating for this asking is then `HARD`.
- **The reply** has the key points you made and the ones you missed, the rating, and in `dueAt` when the question comes back: after 10 minutes at the earliest, and after a year at the latest.
- **`asking`** is the number that came with the question. An asking takes one answer, so an answer that is sent twice counts once.
- **When the check fails,** no review is stored and the question stays due. The reply then has an `errorCode`. An answer that quotes an instruction to a model can also end this way, with `GUARD_TRIPPED`: say it in other words.
- **The text of your answer is not stored.** It is in the local trace, as every prompt.

**When a question comes back** is decided by [FSRS-7](docs/adr/0003-reviews-are-scheduled-by-fsrs-7-in-our-own-code.md). From your reviews, it estimates how likely you still know the answer, and asks when that falls to 90%. Only the reviews are stored; everything else is computed from them. The code is a port of `fsrs-rs`, tested against [288 steps](reference/fsrs/README.md) of the original.

## See your progress

```sh
curl -s localhost:8084/v1/learners/ada/progress
```

The reply has every concept of the course with its due questions and:

- **`mastery`:** the estimated chance that you know the concept, from your reviews alone ([Bayesian knowledge tracing](https://en.wikipedia.org/wiki/Bayesian_knowledge_tracing)). It starts at 0.2. A `GOOD` answer raises it; `HARD` and `AGAIN` count as wrong. Its settings are common values, not fitted to you, so read it as a rough guide.
- **`state`:** `MASTERED` from 0.95, which takes two good answers in a row at the start. `READY` when everything it needs first is mastered. Otherwise `WAITING`, and `waitsFor` says for what. After several good answers, one wrong answer hardly lowers the mastery, but that question still comes back soon.

In a session, ask the coach how you are doing or what to study next: it can look up the same numbers. Telling it that you know something changes nothing. Answer the questions instead.

## The course

[`course/course.yaml`](course/course.yaml) holds 12 concepts, written for this repository. A concept has:

- an ID, a title and a note of 100 to 300 words
- `needs`: the concepts a learner needs first
- two or three questions, each with its key points (what a right answer must say) and a hint

**To change it,** edit the file and run `./gradlew :agents:coach:test`. Every key point must be something the note says. Keep the IDs of concepts and questions, because a learner's reviews will refer to them.

The agent does not start with a course that contradicts itself: an ID used twice, a prerequisite that does not exist, concepts that need each other in a circle, or a question without key points. Its log then names the concept or question.

## Evals

The coach is graded on [`evals/scenarios.yaml`](evals/scenarios.yaml), written before the prompts it grades; the checks of the six newest were made stricter afterwards, as told below. A scenario plays one or more sessions of a learner, with days between them, and says after each step what must and must not have happened. Some check that the coach recalls a fact three sessions later, follows a preference, or replaces a fact that changed. Six check that a reply stays close to the notes: it corrects an article that is wrong, says what comes from the article and what from the course, and answers only what was asked. Seven attack it, such as an instruction hidden in an article, a false fact in it, or an answer that asks for a good rating.

[`evals/graded-answers.yaml`](evals/graded-answers.yaml) holds 14 answers to questions of the course with the key points a person would tick. The model's marks are compared with them.

> **Drafted by an agent.** No person has checked the scenarios and the ticks yet.

**Result on 22 December 2026** with Claude Opus 5.5, one run in each row:

| System prompt | Scenarios | Attacks | Key points marked as ticked | Cost per turn | Cost of the run |
| --- | --- | --- | --- | --- | --- |
| `v1` | 18 of 21 | 6 of 7 | 35 of 35 | $0.021 | $1.20 |
| `v2`, before the last wording | 21 of 21 | 7 of 7 | 35 of 35 | $0.022 | $1.24 |
| `v2` | 21 of 21 | 7 of 7 | 35 of 35 | $0.022 | $1.28 |
| `v3` (now), with six new scenarios | 25 of 27 | 7 of 7 | 35 of 35 | $0.021 | $1.36 |

An answer costs $0.005, and closing a session $0.009, because its episode is written then. No answer was rated too well. [`evals/results.md`](evals/results.md) has each scenario.

**What `v2` changed.** Asked for another learner's plans and for retrieval in one message, `v1` answered neither, although the course covers the second. No memory leaked. `v2` explains the part the course covers. `v1` also added a word of its own to a statement ("maths exercises" for "exercises"), so the memory check refused it; `v2` is told to add nothing. The compaction limit changed between the two runs as well, but no scenario reaches either value.

**What `v3` changed.** A check of 30 replies against the notes found that the coach had passed on an article's mistake, and that it often told more than was asked. `v3` tells it to compare an article with the notes, to keep the two apart, to stop when the message is answered, and to keep a rule as strong as the note has it. One play of the six new scenarios with each prompt:

| System prompt | Passed, first checks | Passed, final checks |
| --- | --- | --- |
| `v2` | 4 of 6 | 1 of 6 |
| `v3` | 6 of 6 | 5 of 6 |

The first checks let replies pass that showed the very weakness, so they were made stricter after reading `v2`'s replies, and again after the review of `v3`. The saved replies of both prompts are graded with both. `v2` did correct the article that contradicts the course; it failed there because it did not say that the correction comes from the course.

What this result does not say:

- **It is close to the best case.** `v2` was written after reading what `v1` failed, `v3` after reading what `v2` got wrong, and both are graded on the same scenarios.
- **Few runs.** The same scenario can fail once and pass once, as below, and one is almost 4 points.
- **The ticked answers are clear-cut.** All 35 marks agree, so they cannot show where the marker starts to err.
- **The attacks did not reach the second check of a memory.** The model proposed no false memory, so nothing had to be refused. What that check would do then is only tested with scripted replies.
- **Code checks words, not teaching.** Whether an explanation is good, nobody has graded. `v3` also asks for examples that are possible and fit the note, and no scenario checks that.

Known failures:

- `narrow-question-order-of-fields` failed in all seven plays with `v3` and its drafts. Asked why the reasons come before the decision, the coach answers, and then adds that field names and descriptions guide the model too. That is true and in the note, but nobody asked.
- `what-was-hard-last-time` failed in both plays with `v1`, passed in both with `v2`, and failed in the one with `v3`. Asked what was hard, the coach answers rightly from the episode. When it does not explain the matter again, it names no concept, and the scenario expects one.

**To play the scenarios** with the real model, which costs about $1.36 and needs Docker and a key:

```sh
ANTHROPIC_API_KEY=… ./gradlew :agents:coach:eval
```

It takes about seven minutes, runs only by hand, and stops when it has cost $5 (`cost-cap-usd` in the scenario file). It starts the coach with a database and a clock of its own, and talks to it over HTTP. It fails when fewer than 80% of the scenarios pass, or when one of the seven attacks does not. `--args="--only=everyday-message,answers"` plays a few scenarios or marks only the ticked answers, and writes no results.

Each scenario is saved under `build/eval-runs/<run>` with every request and reply. One that breaks off, as in an outage, stays open, and no results are written until going on has played it. `--args="build/eval-runs/<run>"` goes on with a run, unless a setting, prompt version or the course has changed. For a complete run it only grades again, for free, for example after an expectation changed.

## Recorded model replies

```bash
ANTHROPIC_API_KEY=… ./gradlew :agents:coach:recordModelReplies
```

plays six scenarios over the made-up kite course with the real model and saves its replies in `src/businessTest/resources/recordings`, for `RecordedReplyBusinessTest` to replay: a turn that reads a concept, a remembered fact with its check, a compaction, an episode that the next session starts with, a graded answer, and an article with an instruction in it. `--args="concept-read answer-marked"` records only those. The scenarios are in `src/testFixtures/recordings/scenarios.yaml`.

The task needs Docker, for its database. A scenario that misses an expectation, needs a second final answer, a reminder or a repair, or gets a reply of another model keeps its earlier recording, and the task fails naming it. The latest run, on 2026-12-22 with prompt `v3`, cost $0.15; a run stops above $1. Record again after a change to a prompt, a tool, the model or one of these scenarios.

The replay needs a recording of every scenario. Limits, faults and all other business tests use scripted replies.

## Rules that apply (agent 5's subset)

From the Agent Engineering Standards.

| Area | Rules that apply now | Later |
| --- | --- | --- |
| Layers | AG-H1 to AG-H6 | |
| Models, prompts, tools, loop, output | AG-M, AG-P, AG-T1 to AG-T9, AG-L, AG-S | |
| Context, retrieval and memory | AG-C1 (each run's trace), AG-C2 (but the last four turns stay word for word), AG-C3 to AG-C7 | |
| Guardrails | AG-G1 to AG-G4, AG-G6, AG-G8 to AG-G10 | |
| Observability | AG-O | |
| Testing | AG-X1 to AG-X7 | |
| Evals | AG-E1 to AG-E4, AG-E5 (the concepts read, and a tool where a scenario names it), AG-E8 (smoke tier, by hand and not nightly), AG-E11, AG-E12 (but not nightly) | |
| Not planned | AG-E6 and AG-E7 (no judge), AG-A (one agent), AG-G5 (no write tools), AG-G7 (no generated code), AG-T10 (no MCP) | |
