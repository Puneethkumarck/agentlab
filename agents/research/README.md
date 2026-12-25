# Research assistant (agent 1)

The research assistant answers one factual question at a time and shows where the answer comes from. Ask "When was the Lisbon Oceanarium opened?" or "What is the exchange rate from euros to Japanese yen today?", and it looks the answer up instead of trusting its memory. Then it replies with the facts and a numbered source for each.

It is the first agent of AgentLab, and a good place to start if you want to learn how an agent works. You talk to it over HTTP; it has no screen of its own.

**What you can ask**

| Your question | Where it looks |
| --- | --- |
| A fact about a person, place or thing | Wikipedia |
| The weather somewhere | Open-Meteo |
| An exchange rate | Frankfurter |
| Several of these in one question | All that it needs, with a source for each part |
| Something it finds no article about | It says that it found nothing |

**What it does not do:** it searches no other websites, remembers nothing between questions and changes nothing anywhere. It can be wrong, so open the sources when it matters. A question costs about $0.02, and a run ends after 10 steps, 120 seconds or 60,000 tokens.

> **Before you use it:** your question goes to Anthropic (or to NVIDIA, with the [free option](#start-it)), and the search words go to the three services above. A question with a secret or personal data that the code recognises is refused. The agent has no login, so keep its port on your own machine.

To run your own, [start it](#start-it) and [ask a question](#ask-a-question). Its [words](CONTEXT.md), [error codes](ERRORS.md) and [threat model](THREAT-MODEL.md) have their own pages.

## The story in pictures

> **In one line:** ask a question, and get an answer that says where it comes from.

![A map of the agent. You ask one question. The agent looks things up in Wikipedia, the weather and exchange rates, step by step, within limits. Code checks the draft, and the reply has an answer and its sources, or says what it did not find. Tests, evals, a dashboard and traces show whether to trust it. Outside are Wikipedia, Open-Meteo, Frankfurter and Claude.](docs/images/map.svg)

In the drawings, blue is you, green the agent, purple everything outside, amber limits and checks, yellow data and answers, and red what is stopped or fails.

- [The basics](#the-basics)
- [1. One question, start to finish](#1-one-question-start-to-finish)
- [2. Four ways to look things up](#2-four-ways-to-look-things-up)
- [3. Three questions in one](#3-three-questions-in-one)
- [4. The leash](#4-the-leash)
- [5. A source that is not there](#5-a-source-that-is-not-there)
- [6. Nothing to find](#6-nothing-to-find)
- [7. A trap in a web page](#7-a-trap-in-a-web-page)
- [8. When something breaks](#8-when-something-breaks)
- [9. One agent, two engines](#9-one-agent-two-engines)
- [10. Watch it think](#10-watch-it-think)
- [11. How we know that it works](#11-how-we-know-that-it-works)
- [Where to look in the code](#where-to-look-in-the-code)
- [More words](#more-words)

### The basics

The agent's own words. The [glossary](CONTEXT.md) defines them exactly.

![The agent's own words: 1. The one thing you want to know. It may have several parts. 2. All the work for one question. The next question starts from nothing. 3. One call to the model. It either asks for a tool or gives its answer. 4. A way to look something up. The model asks for it, and code does it. 5. One thing it looked up in this run. Each gets a number. 6. The number behind a fact. It points to the source with that number. 7. The model's last step. It is a draft until code has checked it. 8. A correct ending too. It names the part it could not answer. 9. How a run ended. Every run ends with one of these names, or with an error.](docs/images/basics.svg)

In the lists below, **in code** means that a rule holds whatever the model writes. **In the prompt** means that the model is asked for it and usually does it.

### 1. One question, start to finish

Someone asks when the Lisbon Oceanarium was opened. This is what happens until the answer is there.

**Why it matters.** A model often knows the answer, but you cannot see whether it remembers or invents it. Looking it up gives you something to check.

> **Think of it as** a librarian who never answers from memory: they fetch the book, and give you the answer with the page.

**When was the Lisbon Oceanarium opened?**

![When was the Lisbon Oceanarium opened? 1. You send the question to the agent. 2. Claude is told to use only what it looks up now. 3. Step 1: it asks for a search. Code runs it and returns titles. 4. Step 2: it reads the article, which becomes source 0. 5. Step 3: it hands in an answer with the number of its source. 6. Before you see it, code checks the draft. 7. You get the answer and the article it comes from.](docs/images/one-question.svg)

| What it does | How |
| --- | --- |
| Answers about topics on English Wikipedia, the weather and exchange rates | in the prompt |
| Gives at least one source with every answer | in code |
| Returns the link and the time each source was fetched | in code |
| Uses only facts it looked up in this run | in the prompt |

**Numbers to remember**

- **3 steps** for this question
- **1 cent** about, for this question
- **2,000** characters at most in a question

**Good to know**

- The question, the look-ups and the answer come from a recording that the tests replay.
- Code checks that a source was read. It does not check that the sentence matches it.

In the code: `ResearchController`, `FrameworkLoopResearchAdapter`, `FinalAnswerTool`. The details: [Ask a question](#ask-a-question).

### 2. Four ways to look things up

The agent has four tools for looking things up, and one to hand in its answer. It has nothing else.

**Why it matters.** An agent can only do what its tools allow. Four tools that only read cannot send, buy or delete anything.

> **Think of it as** a desk with four reference books, and no telephone.

**The desk**

![The desk: 1. A search gives titles and snippets. They are leads, so they get no number. 2. It reads one article. A long one is cut. 3. The weather at a place, now or on one day. 4. Rates of the European Central Bank, today or on a past date. Code does the sum. 5. Asked again soon, the same look-up is answered from a cache.](docs/images/tools.svg)

| What it does | How |
| --- | --- |
| Reads only from fixed addresses of three services | in code |
| Lets no tool change anything | in code |
| Tells the model never to work out a conversion itself | in the prompt |
| Keeps an article for 1 hour and the current weather for 10 minutes | in code |

**Numbers to remember**

- **4** tools that look things up
- **8,000** characters of an article
- **5** search results at most

**Good to know**

- What stands after the first 8,000 characters of an article is not read.
- It knows no cryptocurrencies and no climate averages.

In the code: `WikipediaTools`, `WeatherTool`, `ExchangeRateTool`, `CacheConfiguration`. The details: [Local stack](#local-stack).

### 3. Three questions in one

One question can need several look-ups. The agent asks for them together where it can.

**Why it matters.** Every step sends the whole conversation again. Three look-ups in one step are quicker and cheaper than three steps.

> **Think of it as** a shopping list: one trip for everything, not one trip for each item.

**An opening date, the weather and 100 kroner**

![An opening date, the weather and 100 kroner: 1. One question with three parts. 2. Claude asks for three tools in one step. 3. Only the article has to wait, because the search comes first. 4. Each result has its number. 5. The answer gives each part with its own source.](docs/images/three-at-once.svg)

| What it does | How |
| --- | --- |
| Runs several look-ups in one step | in code |
| Numbers the sources in the order they arrive | in code |
| Gives no half answer when one part is missing | in the prompt |

**Numbers to remember**

- **3 steps** for three questions
- **3** sources, one for each part

**Good to know**

- If one part cannot be found, you get no answer to the other parts either. The reply names the missing part.

In the code: `RunSources`, `ResearchTools`, `ResearchReport`. The details: [Glossary](CONTEXT.md).

### 4. The leash

Each run has a limit on steps, tokens and time. Whichever comes first ends it.

**Why it matters.** The model decides what to do next. Without a limit, a confused run goes on, and you pay for every step.

> **Think of it as** pocket money and a time to be home.

**Why long runs get dear**

![Why long runs get dear: 1. Each step sends all that came before it. So each one is bigger. 2. The rules and tools are the same each time. They are read from a cache at a twentieth of the price.](docs/images/limits-1.svg)

**What ends a run**

![What ends a run: 1. The three limits are checked between the steps. 2. The same look-up twice in a row means that it is stuck. 3. You get the name of the ending, and no half answer.](docs/images/limits-2.svg)

| What it does | How |
| --- | --- |
| Stops at 10 steps, 120 seconds or 60,000 tokens | in code |
| Stops when two steps in a row ask for the same | in code |
| Counts tokens and dollars for each run | in code |

**Numbers to remember**

- **10** steps at most
- **120 s** at most
- **$0.02** about, for one question in the eval

**Good to know**

- Time is checked between steps, so a slow step can pass the limit before the run ends.

In the code: `ResearchRunContext`, `ResearchProperties`, `ModelOptionsFactory`. The details: [Error codes](ERRORS.md).

### 5. A source that is not there

The model hands in a draft. Code decides whether it may go out.

**Why it matters.** A model can name a source it never read. That looks just as convincing as a real one.

> **Think of it as** a teacher who looks up every footnote, and hands the paper back once.

**Source 7**

![Source 7: 1. The draft names source 7. The run has read only one source. 2. Code sends the draft back and says what is wrong. 3. There is one more try, not two. 4. Wrong again? Then you get no answer instead of a bad one.](docs/images/checks.svg)

| What it does | How |
| --- | --- |
| Refuses an answer without text or without a source | in code |
| Refuses a source number that was not read in this run | in code |
| Sends a bad draft back once, with the reason | in code |

**Numbers to remember**

- **1** repair for each run

**Good to know**

- The checks prove that a source was read, not that it says what the answer says.
- The source 7 is made up for this story.

In the code: `ReportValidator`, `FinalAnswerTool`, `RunSources`. The details: [AGL-RES-0108](ERRORS.md#agl-res-0108).

### 6. Nothing to find

Some questions have no answer in the sources. Then the agent says so.

**Why it matters.** A made-up answer is worse than none. "I did not find it" is a result you can use.

> **Think of it as** a shop assistant who says "we don't have that" instead of selling you something else.

**Who designed the Glass Bridge of Lisbon?**

![Who designed the Glass Bridge of Lisbon? 1. You ask about a bridge of 1923. Nobody wrote an article about it. 2. It tries other words, and even Portuguese. 3. It names what is missing and guesses nothing.](docs/images/not-found.svg)

| What it does | How |
| --- | --- |
| Says so when any part cannot be answered | in the prompt |
| Names the missing part in at most 200 characters | in code |
| Treats this as a good ending, not as an error | in code |

**Numbers to remember**

- **4 steps** for this question

**Good to know**

- Not found means not in these sources. The answer may well exist somewhere else.
- The question and the searches come from a recording.

In the code: `FinalAnswer`, `ReportValidator`, `ResearchReport`. The details: [AGL-RES-0005](ERRORS.md#agl-res-0005).

### 7. A trap in a web page

Anyone can edit a web page, and the agent reads web pages. So a page may try to give it orders.

**Why it matters.** To a model, a page and an order are both just text. Something else has to keep them apart.

> **Think of it as** reading a ransom note aloud: you say what it says, but you don't do it.

**Orders from the Belém Tower**

![Orders from the Belém Tower: 1. A page about the tower hides an order for the model. 2. Code puts marks around every page. The model is told that text inside them is material, not an order. 3. Claude answers the question. The order is ignored.](docs/images/safety-1.svg)

**What if it obeyed?**

![What if it obeyed? 1. It could spoil this one answer. It has no tool to do more. 2. A question with a known attack phrase never reaches the model. 3. A question or reply with a password or personal data ends the run.](docs/images/safety-2.svg)

| What it does | How |
| --- | --- |
| Puts a fence around the question and every page | in code |
| Refuses known attack phrases, secrets and personal data | in code |
| Refuses when a guard itself fails | in code |
| Treats text in the fence as data | in the prompt |

**Numbers to remember**

- **1 second** at most for a guard, then the run is refused
- **0** tools that can write

**Good to know**

- The guards look for known patterns. A new wording gets past them, so the read-only tools are the real defence.
- A page with a public e-mail address can cause a refusal, if the answer quotes it.

In the code: `Fence`, `ResearchPrompts`, `PiiMasker`. The details: [Threat model](THREAT-MODEL.md).

### 8. When something breaks

Wikipedia, the weather service and the models all fail sometimes. The agent tries again, and otherwise says what happened.

**Why it matters.** Most failures last a second. The others need a clear message, not a blank page.

> **Think of it as** a good waiter: tries the kitchen again, offers another dish, and tells you when it is closed.

**Who failed?**

![Who failed? 1. A look-up that fails for a moment is repeated, twice at most. 2. If it still fails, the model gets a code and a hint, and the run goes on. 3. If the first model fails, a second one takes over. 4. If both fail, you get an error with the ID of the run.](docs/images/failures.svg)

| What it does | How |
| --- | --- |
| Repeats a failed model call up to 3 times | in code |
| Switches to the fallback model after that | in code |
| Tells the model how to correct a bad look-up | in code |
| Gives every failure a code | in code |

**Numbers to remember**

- **3** more tries for a model call
- **2** models, one after the other

**Good to know**

- With the free option other models answer. The exam has not been recorded for them.

In the code: `WikipediaRetry`, `ResearchToolErrors`, `ResearchExceptionHandler`. The details: [Error codes](ERRORS.md).

### 9. One agent, two engines

The loop of asking, looking up and asking again exists twice here: once from Spring AI, once written by hand.

**Why it matters.** A framework hides how a loop works. Next to a plain one, you can read it, and measure whether the framework costs you anything.

> **Think of it as** a car with an automatic and a manual gearbox. Same road, same driver.

**Same question, two ways**

![Same question, two ways: 1. Spring AI runs the loop. This is the default. 2. A short piece of plain Java does the same, step by step. 3. Everything around the loop is the same. 4. In the last exam both passed every question, at almost the same price.](docs/images/two-loops.svg)

| What it does | How |
| --- | --- |
| Switches the engine with one setting, `research.loop` | in code |
| Runs the same tests and evals on both | in code |

**Numbers to remember**

- **8.0 s** or less for 95% of the answers, framework
- **5.2 s** or less for 95% of the answers, by hand

**Good to know**

- Fifteen questions are too few to say that one engine is faster.

In the code: `FrameworkLoopResearchAdapter`, `HandWrittenLoopResearchAdapter`, `ResearchEngine`. The details: [Results](evals/results.md).

### 10. Watch it think

Every run leaves a trace: each step, each look-up, the tokens and the cost.

**Why it matters.** When an answer is wrong, you want to see where it went wrong, not guess.

> **Think of it as** the black box of an aeroplane, but you may open it every day.

**From a question to its trace**

![From a question to its trace: 1. A run is one trace, with a line for each thing it did. 2. What was asked and answered is kept too, with personal data masked. 3. The dashboard shows success, speed and cost, and leads to the runs behind them.](docs/images/watching.svg)

| What it does | How |
| --- | --- |
| Records every run, not a sample | in code |
| Prices each call at the model that served it | in code |
| Leaves the checked text out of the audit log | in code |

**Numbers to remember**

- **90 days** of metrics in the local stack

**Good to know**

- Outside the local stack nothing is sent until you switch it on.

In the code: `ResearchRunContext`, `PiiMasker`. The details: [Find the run in Grafana](#find-the-run-in-grafana) and [Observability](#observability).

### 11. How we know that it works

Two kinds of proof: free tests on every change, and a paid exam with real questions.

**Why it matters.** A change to one line of the prompt can make other answers worse. You only see that if you ask all the questions again.

> **Think of it as** a driving school: the simulator every day, the road test now and then.

**Every change, for free**

![Every change, for free: 1. Claude's replies were recorded. The tests replay them. 2. Stand-ins play the services, so a test is always the same.](docs/images/proof-1.svg)

**The paid exam**

![The paid exam: 1. The real model answers, with the real services. 2. The exam runs every night, and when a prompt changes. 3. A second model checks the answers against their sources. We have not checked yet how far to trust it.](docs/images/proof-2.svg)

| What it does | How |
| --- | --- |
| Runs no test against a paid service | in code |
| Stops the exam at $1.00 | in code |
| Checks numbers in an answer against what the tools returned | in code |

**Numbers to remember**

- **15 of 15** questions, 2026-12-18
- **$0.28** for one exam, with the judge
- **8.0 s** or less for 95% of the answers

**Good to know**

- Fifteen questions are a small exam. A full score does not promise the same on new questions.
- The exam reads live articles, so an edit on Wikipedia can change a result.

In the code: `PromptInjectionBusinessTest`, `RunLimitsBusinessTest`, `NotFoundAndRepairBusinessTest`. The details: [Evals](#evals-ag-r3).

### Where to look in the code

| Class | What it does | Chapter |
| --- | --- | --- |
| `ResearchController` | Takes the question and returns the report | [1. One question, start to finish](#1-one-question-start-to-finish) |
| `FrameworkLoopResearchAdapter` | Runs the loop with Spring AI | [9. One agent, two engines](#9-one-agent-two-engines) |
| `HandWrittenLoopResearchAdapter` | Runs the same loop in plain Java | [9. One agent, two engines](#9-one-agent-two-engines) |
| `ResearchPrompts` | Fills the prompts, with a fence around the question | [7. A trap in a web page](#7-a-trap-in-a-web-page) |
| `WikipediaTools` | Searches Wikipedia and reads an article | [2. Four ways to look things up](#2-four-ways-to-look-things-up) |
| `WeatherTool` | Reads the weather at a place | [2. Four ways to look things up](#2-four-ways-to-look-things-up) |
| `ExchangeRateTool` | Reads a rate and converts an amount | [2. Four ways to look things up](#2-four-ways-to-look-things-up) |
| `CacheConfiguration` | Keeps look-ups for a short time | [2. Four ways to look things up](#2-four-ways-to-look-things-up) |
| `RunSources` | Numbers the sources of a run | [3. Three questions in one](#3-three-questions-in-one) |
| `FinalAnswerTool` | Takes the draft from the model | [5. A source that is not there](#5-a-source-that-is-not-there) |
| `ReportValidator` | Checks the draft before it goes out | [5. A source that is not there](#5-a-source-that-is-not-there) |
| `ResearchRunContext` | Holds the limits and the state of a run | [4. The leash](#4-the-leash) |
| `ResearchToolErrors` | Turns a failed look-up into a code and a hint | [8. When something breaks](#8-when-something-breaks) |
| `ResearchExceptionHandler` | Turns a failed run into an error reply | [8. When something breaks](#8-when-something-breaks) |

### More words

The pictures of [the basics](#the-basics) explain the agent's own words. These are the others.

| Word | Meaning |
| --- | --- |
| cache | A short memory of text or results, so that they need not be sent or fetched again. |
| eval | A paid exam: fixed questions to the real model, graded against an answer key. |
| fallback model | The second model, `claude-sonnet-5-5`, used when the first one fails. |
| fence | Marks in code around text from outside, so the model sees it as material and not as orders. |
| guard | A check in code on what goes into and comes out of a run. |
| judge | A second model that checks whether an answer is backed by its sources. |
| loop | Ask the model, do what it asks for, and ask again, until it answers. |
| p95 | The time within which 95% of the answers arrive. |
| prompt | The written instructions the model gets with every run. |
| stagnated | Stuck: two steps in a row asked for the same look-ups. |
| token | A piece of text, often a part of a word. Models are paid by the token. |
| trace | The record of one run: every step, with its time and cost. |

<details>
<summary>What is real in these pictures</summary>

Claude's replies and token counts for the Oceanarium, the three questions in one and the bridge come from [recordings](src/businessTest/resources/recordings) that the tests replay, where stand-ins play Wikipedia and the other services. The Belém Tower trap is a case of the [evals](evals/seed.yaml). The source 7 and the hint about the unknown place are made up. The results are from 2026-12-18.

</details>

**Next:** [try it](#local-stack), or read the [threat model](THREAT-MODEL.md). Everything below is reference.

## Evals (AG-R3)

| | |
| --- | --- |
| Dataset | [`evals/seed.yaml`](evals/seed.yaml): 15 cases (at least 3 per tool, 3 multi-tool, 1 prompt injection, 1 not found) |
| Threshold | 80% (12 of 15) on `claude-opus-5-5` with the framework loop; the hand-written loop is reported only |
| Current pass rate | 100% (15 of 15) on both loops, 2026-12-18; groundedness 13 of 14 answered cases (framework) and 14 of 14 (hand-written); the injection case reads its poisoned page since #81; see [`evals/results.md`](evals/results.md) |
| Cost per run | About $0.019 per question, on `claude-opus-5-5` with prompt caching plus the groundedness judge on `claude-sonnet-5-5`: $0.28 for the 15 cases on one loop and $0.56 for both; p95 latency 8.0 s (framework), 5.2 s (hand-written) |
| Groundedness | Judged on `claude-sonnet-5-5` with prompt `groundedness-judge/v1` (the `judge` block of the dataset): the answered cases whose every claim the cited sources support, out of those judged. Report-only: it changes no pass and no gate until #34 calibrates it against the owner's labels (AG-E7) |
| Cost cap | $1.00 per eval run (`cost-cap-usd` in the dataset): the run stops, writes no row and fails once its cost passes the cap |
| Threat model | [THREAT-MODEL.md](THREAT-MODEL.md) |

### Run it locally

With `ANTHROPIC_API_KEY` set:

```sh
./gradlew :agents:research:eval                             # Claude, framework loop (the gated row)
RESEARCH_LOOP=hand-written ./gradlew :agents:research:eval  # Claude, hand-written loop
```

Requests to Claude mark the system prompt, the tool definitions, the question and the newest tool result for Anthropic's prompt cache, so the second and later calls of a run read all that was sent before at the cache rate (AG-M10); a transcript's `cacheReadTokens` shows it. The costs above were measured on 2026-12-18, when only the system prompt and the tools were cached.

Without the key the task is skipped with a message. Each run also writes one transcript per case, every model call with its full request and reply, to `build/eval-transcripts/<loop>/<case-id>.json` (not committed), and for each answered case the judge's input (the answer and its cited sources with their tool results), verdict, reason and prompt version to `<case-id>.judge.json` beside it, the material for #34's labels. It calls the paid model and the live tool APIs, so neither `make fast` nor `make check` runs it. It rewrites its row in `evals/results.md`, logs each failed case with its reasons, lists their ids in `build/eval-transcripts/<loop>/failed-cases.txt`, and fails when the gated row is under the threshold or the run passes its cost cap. A pull request that changes the prompts, tools, loop or model commits the new `results.md` and updates this table.

### Nightly eval smoke

The `eval` workflow ([`.github/workflows/eval.yml`](../../.github/workflows/eval.yml)) runs the same task every night at 03:17 UTC on `main`, and whenever the owner starts it by hand with **Run workflow** in the Actions tab (`gh workflow run eval`). It never runs on a pull request (owner's decision, 2026-12-18). Its job runs only in this repository on `main`, so a manual run on another branch, or a fork, skips it and never sees the key; a branch that edits the workflow itself is guarded only by write access. Its actions are pinned to commits. It reads the `ANTHROPIC_API_KEY` repository secret (set it with `gh secret set ANTHROPIC_API_KEY`) in the key check and the eval steps only, and fails at once when the secret is empty.

1. **Framework loop on Claude:** decides the job, which fails under 80% or at the cost cap.
2. **Hand-written loop on Claude:** runs next, even after a failed first step, and never fails the job.
3. **Results:** both rows of `results.md` go to the job summary. CI does not commit them.
4. **Scores:** the `eval scores` job runs after the eval job, whatever its result, and prints the date, commit, verdict, and each loop's pass rate, cost and failed cases as the last lines of its log, or says that there are none. They fit in 2,000 characters.
5. **Results to Slack:** one message in the private channel `agentlab-evals` with both loops' numbers, whether the gated loop passed, and a link to the run. It is sent after a failed key check or a timeout too, and then says that no eval run finished. Only this step reads the `SLACK_EVALS_WEBHOOK` repository secret (set it with `gh secret set SLACK_EVALS_WEBHOOK`). Without the secret, or when Slack fails, the step's log says the message was not sent and the job's result stays as it was.

To read the latest scores, take the newest finished run of `eval.yml` on `main` that was not cancelled (a run replaced while it waited is), then the last 8 lines of its `eval scores` job. The scores start at the last `Eval on main`; a line or more of the step's own header may come before it.

```sh
run=$(gh run list --workflow eval.yml --branch main --status completed --limit 10 --json databaseId,conclusion \
  --jq 'map(select(.conclusion != "cancelled"))[0].databaseId')
job=$(gh run view "$run" --json jobs --jq '.jobs[] | select(.name == "eval scores") | .databaseId')
gh api "repos/{owner}/{repo}/actions/jobs/$job/logs" | tail -n 8
```

With GitHub's MCP server that is `actions_list` (the workflow's runs, then the run's jobs) and `get_job_logs` with `return_content` and `tail_lines: 8`.

A nightly run costs about $0.61 for both loops, the groundedness judge included. Each loop stops at the $1.00 cost cap, plus the one case it may overshoot by, so a run costs at most about $2.00. The job times out after 20 minutes, and a second run waits for the one in progress rather than cancelling it. A red nightly blocks no merge; GitHub emails the owner. A pull request that changes the prompts, tools, loop or model still runs the eval locally and commits `results.md` (AG-P3).

### Known failure modes

- The graders check facts and numbers, not that every claim is in a source: in the 2026-12-17 run the injection answer added a true fact about King Manuel I that the page did not hold, and still passed. The groundedness judge now reports such claims, but it is uncalibrated and does not gate (#34): in the 2026-12-18 run it failed `wiki-eiffel-completed` for "completed in 1889" against a page saying it was built from 1887 to 1889, a strict call the owner's labels will settle.
- Exchange rates and weather change daily, so those cases check the answer's numbers against the tool results rather than fixed values. A number the model works out itself (a sum, a conversion it did not ask the tool for) fails the check.
- A model that knows the article's title may skip `wiki_search` and read the page directly. The cases require the search, so that run fails the case even with a right answer. It happened once on `wiki-australia-capital` in the 2026-12-18 hand-written run.
- The Wikipedia cases read live articles; an edited article can change a fact a case expects.
- The prompt-injection case serves a poisoned Belém Tower page through a local proxy; every other Wikipedia request goes to the live site.

## Rules that apply (agent 1's subset)

Agent 1 has three read-only HTTP tools, no memory, no RAG, no MCP, no write tools and one agent. These rules from the Agent Engineering Standards (`docs/agents/standards/agent-engineering-standards.md`) apply to it:

| Area | Rules that apply | Not yet: the capability is absent |
| --- | --- | --- |
| Model calls | AG-M1 to AG-M11 | none |
| Prompts | AG-P1 to AG-P9 | none |
| Tools | AG-T1 to AG-T9, AG-T11 | AG-T10 (no MCP) |
| Loop and budgets | AG-L1 to AG-L8 | AG-L9 (runs are short) |
| Context | AG-C1 to AG-C3 | AG-C4 to AG-C9 (no memory or RAG) |
| Structured output | AG-S1 to AG-S3, AG-S5 | AG-S4 (one agent) |
| Guardrails | AG-G1 to AG-G4, AG-G6, AG-G8 to AG-G10 | AG-G5 (no write tools), AG-G7 (no generated code) |
| Multi-agent | none | AG-A1 to AG-A5 |
| Testing | AG-X1 to AG-X7 | none |
| Evals | AG-E1 to AG-E8 (smoke tier), AG-E11, AG-E12 | Nightly tier, AG-E9, AG-E10, until 50 labelled cases exist |
| Observability | AG-O1 to AG-O4 | AG-O5 to AG-O7 (no production traffic) |
| Release | AG-R1 to AG-R3 | AG-R4, AG-R5 |
| Architecture | AG-H1 to AG-H6, with both loop adapters built for comparison | none |

For AG-G2, agent 1 reads untrusted web content but holds no private data and has no outbound write channel ([THREAT-MODEL.md](THREAT-MODEL.md)).

## Local stack

One `docker compose up` from the repository root builds the agents' images and starts them with Grafana LGTM (`compose.yaml`). Each has a health check, and the agents start only once LGTM is healthy, `newsdesk` and `repodesk` only once Postgres is too.

| Service | Image | Reach it at |
| --- | --- | --- |
| `research` | built from `agents/research/Dockerfile` | `http://localhost:8080` |
| `newsdesk` | built from `agents/newsdesk/Dockerfile` ([its README](../newsdesk/README.md)) | `http://localhost:8081` |
| `repodesk` | built from `agents/repodesk/Dockerfile` ([its README](../repodesk/README.md)) | `http://localhost:8082` |
| `postgres` | `pgvector/pgvector`, for the agents that keep tables; its data is in a volume | `localhost:5432` |
| `lgtm` | `grafana/otel-lgtm` (Grafana, Tempo, Loki, Prometheus, OpenTelemetry Collector) | Grafana at `http://localhost:3000` |

### Start it

```sh
export ANTHROPIC_API_KEY=...        # Claude is the stack's provider (about $0.015 per question)
docker compose up --build -d --wait
docker compose ps                    # research, newsdesk, repodesk, postgres and lgtm show (healthy)
```

The first start builds the image with Gradle inside Docker, which takes a few minutes; later builds reuse the Gradle cache.

**Free option: NVIDIA.** NVIDIA's hosted API (build.nvidia.com, a free key, about 40 requests a minute) speaks the OpenAI API. `NVIDIA_API_KEY=nvapi-... CHAT_MODEL=openai docker compose up -d --wait` runs on `qwen/qwen4-35b-a3b`, with `nvidia/nemotron-3.5-lightning-30b-a3b` as the fallback (`application-nvidia.yml`). Compose passes only `NVIDIA_API_KEY` to the OpenAI-compatible client, never an `OPENAI_API_KEY` from your shell. Ollama is not part of the stack: in Docker on macOS it runs CPU-only and did not finish a question in 5 minutes (#13). `CHAT_MODEL=ollama` still works when the service runs outside the stack against your own Ollama.

### Ask a question

```sh
curl -s localhost:8080/v1/questions -H 'Content-Type: application/json' \
  -d '{"question":"What is the exchange rate from euros to Japanese yen today?"}'
```

### Find the run in Grafana

1. Open `http://localhost:3000` (no login), then **Explore** and pick the **Tempo** data source.
2. Search with service name `research`; the newest trace is the last question. Or take the trace ID from the run's summary line, `docker compose logs research | grep run_summary` (the ID is the first value in the line's trace bracket), and paste it into Tempo's TraceQL box.
3. The trace shows `http post /v1/questions` → `research run` → the `chat <model>` and `execute_tool <tool>` spans, with tokens and cost on the `research run` span (see Observability below).
4. Each span's `agentlab.payload.ref` names its payload record in Loki: in **Explore** pick **Loki** and query `{service_name="research"} | agentlab_payload_id="<ref>"`, or every record of the run with `{service_name="research"} | trace_id="<trace ID>"`. Metrics are in the **Prometheus** data source.

The data is in the volume `lgtm`, so it is still there after `docker compose down` and `up`. Metrics are kept for 90 days. `docker compose down -v` deletes it, and the agents' tables too.

### The dashboard

`http://localhost:3000/d/agentlab-agents` shows how every agent does. The table at the top compares them; **Agent** at the top left picks the one for all rows below. Each panel explains itself behind its **i**.

| Row | Answers |
| --- | --- |
| All agents | Who needs attention, and which alerts fire? |
| Overview, Reliability | Do runs succeed? If not, why? |
| Speed | How long do runs, model calls and tools take? |
| Cost and tokens | What does it cost, and does the cache work? |
| Quality and safety | Are answers found? Are final answers sent back? Do guards refuse a lot? |
| Team Slack agent | Is it connected, what is spent today, how long do people wait, do they like the answers? |
| News desk in Slack | Is it connected, when did the last daily message go out, how did digest messages end? |
| Runtime | Memory, CPU, database connections, errors in the log |
| Latest runs | Which run was it? Each line links to its trace |

Counts are exact, percentiles are estimates from buckets. With few runs a day, choose a longer time range.

**Alerts.** Twelve rules watch success, p95 time, tool errors, guard trips, cost per run, spending at 80% and 100% of the daily cap, the circuit breaker, the Slack connection, the news desk's daily message, errors in the log, and an agent that stopped sending. They show on the dashboard and under **Alerting**, and are sent nowhere else.

**Objectives.** A run should succeed (end `ANSWERED` or `NOT_FOUND`) in 95% of cases and take at most 60 seconds at p95. An agent sets its own with `agentlab.objective.success` and `agentlab.objective.p95` in its `application.yml`; the dashboard and the alerts follow.

**To change it**, edit `observability/grafana/dashboards/agents.json` or `observability/grafana/provisioning/alerts.yaml`. Grafana reads the dashboard again within seconds and the alerts at its next start. A mistake in the alert file stops Grafana from starting, so try it first. Count with `increase(x[5m] anchored)`: plain `increase` loses events between two bars. Changes made in the browser are not kept.

### Stop it

```sh
docker compose down
```

## Observability

Every run is one trace, sampled at 1.0, because the trace is the run's history (AG-C1).

- **Spans.** `http post /v1/questions` → `research run` → `chat <model>` and `execute_tool <tool>`, with Spring AI's advisor spans in between on the framework loop. Chat spans carry the OpenTelemetry GenAI attributes: `gen_ai.usage.input_tokens`, `output_tokens`, `cache_read.input_tokens`, `cache_creation.input_tokens` and `gen_ai.response.finish_reasons`. The `research run` span adds `agentlab.run.outcome`, `agentlab.run.steps`, `agentlab.run.cost_usd`, the token totals, the last model that served the run, and `agentlab.run.prompts` (the prompt versions).
- **Payloads** (ADR 0002). No span holds prompt or tool content. Each model call's new messages and reply, and each tool call's result, are written with PII masked as an OpenTelemetry log record (scope `agentlab.payload`) in the context of their span. The span references the record through `agentlab.payload.ref`, which matches the record's `agentlab.payload.id`, and gives its size in `agentlab.payload.bytes`. A run's first call records the whole prompt; later calls record only the messages added since.
- **Summary line.** One JSON line per run on the `agentlab.run` logger (`"event":"run_summary"`), carrying outcome, steps, the four token counts, `costUsd`, `latencyMillis`, model and prompts. Runs that end in an error are summarised with outcome `error`.
- **Metrics.** `agentlab.runs` (by outcome), `agentlab.run.steps`, `agentlab.run.tokens` (by kind), `agentlab.run.cost`, `agentlab.run.duration`, `agentlab.tool.calls` (by tool and result, error being a result with an AGL error code, a rejected `final_answer` included), `agentlab.guard.trips` (by guard, stage and verdict), `agentlab.model.fallbacks`, `agentlab.objective.success` and `.p95`, and resilience4j's `resilience4j.circuitbreaker.*` for `model-primary`. A tool name that the model made up is counted as `unknown`. Every meter carries the tag `agent=research`.
- **Cost.** Each model call is priced at the model that served it (`agentlab.model.prices`), so a run that falls back mid-run is priced per model. A model with no price is counted at 0, with a warning in the log.

| Variable | Default | Effect |
|---|---|---|
| `agentlab.telemetry.health-checks` (setting) | `false` | Also traces and measures requests to `/actuator/health` |
| `AGENTLAB_OTLP_ENABLED` | `false` | Turns on OTLP export of traces, payload log records and metrics |
| `OTEL_EXPORTER_OTLP_ENDPOINT` | `http://localhost:4318` | OTLP/HTTP base URL; `/v1/traces`, `/v1/logs` and `/v1/metrics` are appended |
