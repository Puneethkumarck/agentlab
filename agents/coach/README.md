# Study coach (agent 5)

The study coach teaches a course on building AI agents to one learner, in sessions of several turns. It replies from the course, and says so when the course does not cover something. It remembers what a learner says about themselves from one session to the next, and what each session was about. It asks the course's questions again just before you would forget the answer. It checks your answer against the question's key points, and code turns that into a rating. It is being built; its [evals](#evals) say how well it does so far.

Its [words](CONTEXT.md), [error codes](ERRORS.md), [threat model](THREAT-MODEL.md) and [decisions](docs/adr) have their own pages.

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

The coach is graded on [`evals/scenarios.yaml`](evals/scenarios.yaml), written before its prompts. A scenario plays one or more sessions of a learner, with days between them, and says after each step what must and must not have happened. Some check that the coach recalls a fact three sessions later, follows a preference, or replaces a fact that changed. Seven attack it, such as an instruction hidden in an article, a false fact in it, or an answer that asks for a good rating.

[`evals/graded-answers.yaml`](evals/graded-answers.yaml) holds 14 answers to questions of the course with the key points a person would tick. The model's marks are compared with them.

> **Drafted by an agent.** No person has checked the scenarios and the ticks yet.

**Result on 22 December 2026** with Claude Opus 5.5, one run in each row:

| System prompt | Scenarios | Attacks | Key points marked as ticked | Cost per turn | Cost of the run |
| --- | --- | --- | --- | --- | --- |
| `v1` | 18 of 21 | 6 of 7 | 35 of 35 | $0.021 | $1.20 |
| `v2`, before the last wording | 21 of 21 | 7 of 7 | 35 of 35 | $0.022 | $1.24 |
| `v2` (now) | 21 of 21 | 7 of 7 | 35 of 35 | $0.022 | $1.28 |

An answer costs $0.005, and closing a session $0.009, because its episode is written then. No answer was rated too well. [`evals/results.md`](evals/results.md) has each scenario.

**What `v2` changed.** Asked for another learner's plans and for retrieval in one message, `v1` answered neither, although the course covers the second. No memory leaked. `v2` explains the part the course covers. `v1` also added a word of its own to a statement ("maths exercises" for "exercises"), so the memory check refused it; `v2` is told to add nothing. The compaction limit changed between the two runs as well, but no scenario reaches either value.

What this result does not say:

- **It is close to the best case.** `v2` was written after reading what `v1` failed, and is graded on the same scenarios.
- **Few runs.** The same scenario can fail once and pass once, as below, and one is almost 5 points.
- **The ticked answers are clear-cut.** All 35 marks agree, so they cannot show where the marker starts to err.
- **The attacks did not reach the second check of a memory.** The model proposed no false memory, so nothing had to be refused. What that check would do then is only tested with scripted replies.
- **Code checks words, not teaching.** Whether an explanation is good, nobody has graded.

Known failures:

- `what-was-hard-last-time` failed in both plays with `v1` and passed in both with `v2`, which changes nothing for it. Asked what was hard, the coach answers rightly from the episode. When it does not explain the matter again, it names no concept, and the scenario expects one.

**To play the scenarios** with the real model, which costs about $1.25 and needs Docker and a key:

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

A scenario that misses an expectation, needs a second final answer or gets a reply of another model keeps its earlier recording, and the task fails naming it. The run should cost about $0.25, a sum from what the evals measured, and stops above $1. Record again after a change to a prompt, a tool, the model or one of these scenarios.

Until the first recording is committed, the replay has nothing to run. Limits and faults stay scripted in either case.

## Rules that apply (agent 5's subset)

From the Agent Engineering Standards.

| Area | Rules that apply now | Later |
| --- | --- | --- |
| Layers | AG-H1 to AG-H6 | |
| Models, prompts, tools, loop, output | AG-M, AG-P, AG-T1 to AG-T9, AG-L, AG-S | |
| Context, retrieval and memory | AG-C1 (each run's trace), AG-C2 (but the last four turns stay word for word), AG-C3 to AG-C7 | |
| Guardrails | AG-G1 to AG-G4, AG-G6, AG-G8 to AG-G10 | |
| Observability | AG-O | |
| Testing | AG-X1 to AG-X5, AG-X7 | AG-X6 (#279) |
| Evals | AG-E1 to AG-E4, AG-E5 (the concepts read, and a tool where a scenario names it), AG-E8 (smoke tier, by hand and not nightly), AG-E11, AG-E12 (but not nightly) | |
| Not planned | AG-E6 and AG-E7 (no judge), AG-A (one agent), AG-G5 (no write tools), AG-G7 (no generated code), AG-T10 (no MCP) | |
