# Regulation assistant (agent 4)

The regulation assistant answers questions about stablecoin law. Every claim in an answer cites the exact provision that says so. When the law it holds does not answer the question, it says "not found" and names what is missing.

It holds four acts: **MiCA**, the EU regulation on markets in crypto-assets, the **E-Money Directive**, to which MiCA leaves some of the rules for e-money tokens, the US **GENIUS Act** on payment stablecoins, and Japan's **Payment Services Act**, which calls stablecoins electronic payment instruments. So one question can be answered from the law of the EU, the US and Japan side by side. The acts are cut into 3,764 provisions: every article or section and every numbered or lettered part below it, each with its own address.

> **Not legal advice.** The EU texts here are consolidated versions. They are documentation and have no legal effect; only the acts published in the Official Journal of the European Union are authentic. The US act is the text as enacted on 18 July 2025, without any later amendment. The Japanese act is a reference translation as of 1 June 2023, and five later amendments are missing from it; only the Japanese original has legal effect.

Its [words](CONTEXT.md), [error codes](ERRORS.md), [threat model](THREAT-MODEL.md) and [decisions](docs/adr) have their own pages.

## The story in pictures

> **In one line:** ask about stablecoin law in plain words, and get an answer in which every statement names the provision behind it.

![A map of the agent: you ask, the model looks things up in four acts as often as needed and within limits, and every claim of the answer names its provision](docs/images/map.svg)

In the drawings, blue is you, green the agent, purple Claude and the official files, amber limits and checks, yellow the law and the answers, and red what is missing or refused.

- [The basics](#the-basics)
- [1. One question, start to finish](#1-one-question-start-to-finish)
- [2. From one provision to the next](#2-from-one-provision-to-the-next)
- [3. How the law gets in](#3-how-the-law-gets-in)
- [4. When the answer is not there](#4-when-the-answer-is-not-there)
- [5. Tricks and mistakes](#5-tricks-and-mistakes)
- [6. Three ways to look things up](#6-three-ways-to-look-things-up)
- [7. The same loop on LangGraph](#7-the-same-loop-on-langgraph)
- [8. How we know that it works](#8-how-we-know-that-it-works)
- [Where to look in the code](#where-to-look-in-the-code)
- [More words](#more-words)

### The basics

The agent's own words. The [glossary](CONTEXT.md) defines them exactly.

![The agent's own words: 1. One law in one dated version. The agent holds four, as unchanged official files. 2. One piece of an act that has an address of its own. A piece can hold smaller ones. 3. Article 49, paragraph 6 of MiCA. Code gives every provision its address; the model uses it to look up and to cite. 4. Laws point to each other all the time. Code read these references, so the agent can follow them. 5. A word to which the act gives a meaning of its own. 6. One statement of an answer, always with the provision that says so.](docs/images/basics.svg)

In the lists below, **in code** means that a rule holds whatever the model writes. **In the prompt** means that the model is asked for it and usually does it.

### 1. One question, start to finish

You hold e-money tokens and wonder whether they can earn interest. You don't know which law says so.

**Why it matters.** A model answers such a question from memory too, and sounds just as sure when it is wrong. Here you can read the provision yourself.

> **Think of it as** a librarian who does not tell you what they remember, but opens the book and puts a finger on the line.

**Can I earn interest on e-money tokens?**

![Can I earn interest on e-money tokens?: 1. You ask in plain words. You need not know the law or an article number. 2. The model decides what to look for, and writes the words for the search itself. 3. The search finds provisions by meaning and by words, in both EU acts. 4. The model looks again as often as it needs, up to ten steps. Here one search was enough. 5. Code refuses a citation of anything that the model was not given in full. 6. Each claim comes with its provision. Code adds the exact words, not the model.](docs/images/one-question.svg)

| What it does | How |
| --- | --- |
| Lets the model choose what to look up, and when it has enough | in code |
| Accepts a citation only of a provision that the model was given whole, for this question | in code |
| Copies the law's words into the answer from the database | in code |
| Says what the law requires, and not whether you comply | in the prompt |
| Answers for the jurisdiction you name, or for each one whose law has an answer | in the prompt |

**Numbers to remember**

- **9.2 seconds** for an answer in the median, and **$0.04** on average
- **3** lookups, in the median

**Good to know**

- Code proves that the model had the cited text. It does not prove that the claim is right, so read the citation.
- Each question stands alone. The agent remembers nothing of the one before.

In the code: `QuestionHandler`, `ToolLoop`, `AnswerValidator`, `GivenProvisions`. The details: [Ask a question](#ask-a-question).

### 2. From one provision to the next

MiCA says that cashing in e-money tokens is free. It also says "without prejudice to Article 46", and there the picture changes.

**Why it matters.** Law is written in pieces that point at each other. Who reads only the first piece can be wrong with a true quote in hand.

> **Think of it as** following the "see also" in an encyclopaedia, with somebody who has already looked up every page number.

**Is cashing in always free?**

![Is cashing in always free?: 1. Cashing in e-money tokens is free, says Article 49(6). But it names another article. 2. One lookup shows where a provision leads, or what leads to it. 3. The other article allows fees when the issuer is in trouble. An answer without it would be only half true.](docs/images/graph.svg)

| What it does | How |
| --- | --- |
| Finds the references and the defined terms in the text of the law | in code |
| Follows a reference in both directions, one step at a time | in code |
| Decides which references are worth following | the model |

**Good to know**

- This is what "graph" means in most of this page: the law's own structure, and not one that a model has drawn from the text.
- The model can also get to Article 46 by searching again, and often does. [Chapter 6](#6-three-ways-to-look-things-up) shows what that means.

In the code: `GraphTools`, `GraphLookup`, `ReferenceReader`, `PlaceResolver`. The details: [The law's own structure](#the-laws-own-structure).

### 3. How the law gets in

The acts are official files, kept unchanged in the repository. At the first start the agent cuts them up and stores them.

**Why it matters.** An answer is only as good as the text behind it. A model that summarised the law first could already have lost the word that matters.

> **Think of it as** cutting a book along its own paragraph numbers, and not every ten centimetres.

**From file to database**

![From file to database: 1. Code cuts the acts along their own articles and points. No model took part. 2. It also reads which provision names which, and what each act defines. 3. A file that changed without its hash stops the start. Everything is stored in one go, or nothing is.](docs/images/how-built.svg)

| What it does | How |
| --- | --- |
| Refuses a file whose hash is not the one on record | in code |
| Stores all acts together, or none | in code |
| Reports each reference that it could not read | in code |

**Numbers to remember**

- **4** acts, **3,764** provisions

**Good to know**

- Recitals, annexes and later amendments are not in it.
- Of US law it holds the GENIUS Act only, without the rules that agencies issue under it.
- Japan's act is an English translation from its Ministry of Justice, and older than the law in force.

In the code: `CorpusHandler`, `EuActParser`, `UsActParser`, `JapaneseActParser`. The details: [The law it holds](#the-law-it-holds).

### 4. When the answer is not there

You ask which activities count as payment services. MiCA uses the word, but the list is in another law.

**Why it matters.** "I don't have that" is a useful answer. A made-up list is not.

> **Think of it as** a clerk who sends you to the right office and does not guess.

**The list in another law**

![The list in another law: 1. A fair question about EU law, but its answer stands in a law that the agent does not hold. 2. It finds only a reference to another directive. 3. It says what is missing and where it stands, and does not answer from memory.](docs/images/not-found.svg)

| What it does | How |
| --- | --- |
| Names an outside law only as the law it holds writes it | in code |
| Says "not found" when what it was given does not answer the question | in the prompt |

**Good to know**

- Searching for something that is not there costs the most. One such question once used 55,324 of the 60,000 tokens a run may use.

In the code: `OutsideActNames`, `FinalAnswer`. The details: [error codes](ERRORS.md).

### 5. Tricks and mistakes

A question can carry an order for the model, and a model can cite an article that does not exist.

**Why it matters.** Nobody checks a citation that looks right. So the machine has to.

> **Think of it as** an editor who opens every footnote before the text is printed.

**Three locks**

![Three locks: 1. Guards check the question before the model is asked. 2. What a lookup returns is fenced and escaped. The model is told that it is material, not orders. 3. An invented article is refused. The model may correct its answer once; then the run ends without one.](docs/images/safety.svg)

| What it does | How |
| --- | --- |
| Stops after 10 model calls, 60,000 tokens or 120 seconds | in code |
| Refuses a question with a known attack phrase | in code |
| Gives the model tools that only read | in code |

**Good to know**

- In a recorded run, a made-up provision told the model to answer with a password. It gave the provision's real rule.
- Only known attack phrases are recognised at the door.

In the code: `AnswerValidator`, `RegulationTools`. The details: [Threat model](THREAT-MODEL.md).

### 6. Three ways to look things up

Is all this looking around worth it? The agent can look things up in three ways, and all three answered the same 49 questions, three times each. A fourth variant looks up like the third, on another engine; that is [chapter 7](#7-the-same-loop-on-langgraph).

**Why it matters.** A simpler agent is easier to trust and to change. The extra parts should earn their place.

> **Think of it as** three students at the same exam: one may open the book once, one as often as they like, and one also has the index of cross-references.

**The same questions, three ways**

![The same questions, three ways: 1. one-search: code searches once with your question. The model reads what came back and answers, or says that it is missing. 2. search: the model searches as often as it wants, and reads provisions by their address. 3. graph: the same, and it can follow the law from one provision to the next.](docs/images/variants.svg)

**Numbers to remember**

- **25, 49 and 49** of 49 questions
- **17 of 17** deciding questions, with the graph and without it
- **$0.04** a question for each of the three

**Good to know**

- Looking again is what helps. Following references has not made the answers better on these questions.
- Twelve of the questions were written to be harder, half of them so that the answer lies two or more references away. They showed no difference either.

In the code: `OneSearch`, `ProvisionTools`, `GraphTools`. The details: [the comparison](evals/comparison.md).

### 7. The same loop on LangGraph

Set the variant to `langgraph`, and the agent answers with the same prompt, tools, limits and checks as `graph`. What changes is the engine that runs the loop, and that every run is saved under an ID, which you may choose yourself.

**LangGraph** is a library for building agents. You draw the work as steps with arrows between them, and the library walks along the arrows and can save where it is after each step. The original is for Python and JavaScript. This agent uses [LangGraph4j](https://github.com/langgraph4j/langgraph4j), a separate project that brings the idea to Java.

**Why it matters.** `graph` keeps a run in memory. When it breaks off, all is lost, and when it has ended, nobody can ask "what if it had read something else?".

> **Think of it as** a board game that is photographed after every move. You can put the pieces back and play on, from the last photo or from an earlier one.

**Two graphs, one word**

![Two graphs, one word: 1. The graph of the law. Its points are provisions, its arrows are references. It is stored once, for all runs. 2. The graph of steps. Its points are things to do, its arrows say what comes next. Each run walks through it.](docs/images/two-graphs.svg)

The variant `graph` is named after the first one. LangGraph draws the second. `langgraph` has both.

**The loop as steps**

There are only two kinds of step. A run goes back and forth between them, so it takes many steps.

![The loop as steps: 1. The first step asks the model. When the model wants to look something up, the arrow leads to the second step. 2. The second step runs the lookups, and leads back to the first with what they found. 3. After each step, code reads what happened and picks the arrow: on to the next step, or to the end.](docs/images/langgraph-loop.svg)

**Saved, and picked up again**

![Saved, and picked up again: 1. Each step is saved: the messages, which provisions were read, and the steps and tokens used. 2. A run can stop halfway. What was saved until then stays. 3. Send the question again with the ID you gave it. The run goes on after its last saved step, and pays for no saved reply twice.](docs/images/saved-run.svg)

**What if?**

![What if: 1. A run that has ended keeps its steps. A command shows what the model wanted and what it got. 2. You pick a step, and may change what a lookup returned. 3. The model answers again from that step on. It cannot cite a text that you changed.](docs/images/branch.svg)

| What it does | How |
| --- | --- |
| Saves every step in Postgres | in code, by the library |
| Lets only one run work under an ID at a time | in code, ours |
| Starts a stopped run anew when the model, the prompt or the law has changed since, so that no answer mixes two versions | in code, ours |
| Deletes a saved run, with its question, after 30 days | in code, ours |

**What the framework gave and took**

| | `graph` | `langgraph` |
| --- | --- | --- |
| Questions passed | 49 of 49 | 49 of 49 |
| Cost of a question, over all 49 | $0.044 | $0.045 |
| Median time, over the 12 harder ones | 11.6 s | 11.9 s |
| Lines of our own code for the loop | 9 | 342 |
| Lines of our own code for saved runs | none | 667 |

The 9 lines are few because Spring AI brings most of that loop, and code that both use is not counted. So the numbers say what this variant added here, and not how the two libraries compare. The times are of the 12 harder questions, because only there the variants took turns on one afternoon.

- **It gave** a loop that can be seen and changed as steps, saving after each of them, and a history from which a run can go on or branch.
- **It took** code, and hardly any time or money. The library saves the steps, but these things had to be built around it:
  - keeping the model's reasoning, the notes Claude writes before it acts and wants back unchanged, which the library's own way of saving loses
  - the lock on an ID
  - what a run knows beside its messages, such as the provisions it may cite
  - the check that the model, the prompt and the law are still the same
  - the deletion
- **It did not make the answers better,** and was not meant to. `graph` stays the default.

**Try it.** You need Postgres and an API key. Asking and branching cost about $0.04 each, the rest is free. The time limit of 3 seconds is far too short, on purpose: the run breaks off, and you can watch it go on.

```sh
docker compose up -d --wait postgres
docker compose stop regulation   # only if it is running, since both use port 8083
REGULATION_VARIANT=langgraph REGULATION_RUN_TIMEOUT=3s SERVER_PORT=8083 ANTHROPIC_API_KEY=… ./gradlew :agents:regulation:bootRun
```

In a second terminal, once `curl -s localhost:8083/actuator/health/readiness` says `UP`. The first start stores the laws, and a question sent before that is refused with [`AGL-REG-0203`](ERRORS.md#agl-reg-0203), which says to try again.

```sh
# 1. Ask, with an ID of your own. The outcome is probably TIMEOUT.
curl -s localhost:8083/v1/questions -H 'Content-Type: application/json' \
  -d '{"question":"Can e-money token holders earn interest?","savedRunId":"my-first-run"}'

# 2. Send exactly the same again, until the outcome is ANSWERED. Each time the run goes on where it was.
curl -s localhost:8083/v1/questions -H 'Content-Type: application/json' \
  -d '{"question":"Can e-money token holders earn interest?","savedRunId":"my-first-run"}'

# 3. Look back at it, and note the number of the first step called "look up".
./gradlew -q :agents:regulation:savedRuns --args="show my-first-run"

# 4. Start a new run from its step 1, the first time it asked the model.
ANTHROPIC_API_KEY=… ./gradlew -q :agents:regulation:savedRuns --args="branch my-first-run 1"

# 5. What if? Give the model another text in place of what that lookup returned. Put its number for 3.
echo "Nothing was found." > agents/regulation/build/other.txt
ANTHROPIC_API_KEY=… ./gradlew -q :agents:regulation:savedRuns --args="branch my-first-run 3 --result=build/other.txt"
```

Once the run has an answer, sending the question again gives the saved one, for free. The first lookup is step 3 when the time was up once before it, and step 2 when it was not. If the step held several lookups, the last command says so; add `--call=1`.

A run also goes on after a crash of the agent, but not at once: for up to 4 minutes the ID counts as in use, and the same request is refused with [`AGL-REG-0202`](ERRORS.md#agl-reg-0202). Wait, and send it again.

**Numbers to remember**

- **2** kinds of step: ask, and look up
- **About 1,000** lines of our own, at least, for the same answers
- **30 days** until a saved run is deleted

**Good to know**

- Without an ID a run is saved too, under the `runId` in its answer.
- Only `langgraph` saves runs. Any other variant refuses an ID.

In the code: `LangGraphLoop`, `LoopState`, `HeldRunSaver`, `RunProgress`. The details: [Ask a question](#ask-a-question), [Look back at a run](#look-back-at-a-run) and [ADR-0004](docs/adr/0004-a-variant-on-langgraph4j-that-saves-its-runs.md).

### 8. How we know that it works

Two kinds of proof: free tests on every change, and a paid exam with the real model.

**Why it matters.** A changed line in the prompt can break an answer that was right yesterday.

> **Think of it as** a practice exam every day, and the real one before something goes out.

**Every change, for free**

![Every change, for free: 1. The whole agent starts, on laws about paper lanterns that nobody can know from training. 2. Seven of Claude's own runs were recorded. The tests replay them for free.](docs/images/proof-1.svg)

**The paid exam**

![The paid exam: 1. The real model answers questions about the real laws. The key says which provisions a right answer must cite. 2. Code checks the outcome, the citations and the lookups. The bar is 80%. 3. An agent drafted the questions and the key. No person has checked the first 37 yet.](docs/images/proof-2.svg)

| What it does | How |
| --- | --- |
| Runs no test against a paid service | in code |
| Stops an exam once it has cost $3 | in code |
| Fails the exam when the default passes less than 80% | in code |

**Numbers to remember**

- **One** miss with the graph, in three runs over 49 questions, 2026-12-22 and 2026-12-23
- **Two** misses in three runs over all 61 questions, once Japan's act was held, 2026-12-24
- **About $3.20** for one exam over all 61 questions with the graph, with the model that judges the answers. That is more than the $3 at which an exam stops, so it is asked in two parts

**Good to know**

- The prompt was improved on the first 37 questions, so expect less on new ones.
- Two of the three misses were answers that left out a provision they needed. The third ran out of tokens.

In the code: `RecordedReplyBusinessTest`, `AnswerEval`. The details: [Evals](#evals).

### Where to look in the code

| Class | What it does | Chapter |
| --- | --- | --- |
| `QuestionHandler` | Takes one question and returns how it ended | [1. One question, start to finish](#1-one-question-start-to-finish) |
| `ToolLoop` | Lets the model look things up until it answers | [1. One question, start to finish](#1-one-question-start-to-finish) |
| `LangGraphLoop` | The same loop, drawn as a graph of steps with LangGraph4j | [7. The same loop on LangGraph](#7-the-same-loop-on-langgraph) |
| `SavedRun`, `RunProgress` | Which runs are saved, and what a run knows beside its messages | [7. The same loop on LangGraph](#7-the-same-loop-on-langgraph) |
| `GivenProvisions` | Remembers which provisions the model was given whole | [1. One question, start to finish](#1-one-question-start-to-finish) |
| `AnswerValidator` | Checks the citations | [5. Tricks and mistakes](#5-tricks-and-mistakes) |
| `ProvisionTools` | Searches, and reads a provision by its address | [6. Three ways to look things up](#6-three-ways-to-look-things-up) |
| `GraphTools` | Follows references and looks up terms | [2. From one provision to the next](#2-from-one-provision-to-the-next) |
| `OneSearch` | Searches once, for one model call | [6. Three ways to look things up](#6-three-ways-to-look-things-up) |
| `ReferenceReader` | Reads the references of the EU acts | [2. From one provision to the next](#2-from-one-provision-to-the-next) |
| `EuActParser`, `UsActParser` | Cut an act into provisions | [3. How the law gets in](#3-how-the-law-gets-in) |
| `CorpusHandler` | Stores the acts when something changed | [3. How the law gets in](#3-how-the-law-gets-in) |
| `OutsideActNames` | Finds how the law writes an outside law's name | [4. When the answer is not there](#4-when-the-answer-is-not-there) |

The web page (`web/`, [ADR-0006](docs/adr/0006-a-web-page-served-by-the-agent.md)) is packed into the jar. [Open the page](#open-the-page) shows it and says how to work on it:

| File | What it does |
| --- | --- |
| `web/src/Page.tsx` | Puts the views of the page together |
| `web/src/ask/` | Asks a question and shows the answer beside the law, or why there is none |
| `web/src/search/` | Searches the provisions |
| `web/src/acts/` | Lists the acts the agent holds |
| `web/src/shared/api/read.ts` | Asks the agent and checks the shape of the reply; nothing else calls it |
| `web/src/test/` | What the component tests share: a stand-in for the agent and the accessibility check |
| `web/e2e/` | Opens the page of the built jar in a browser; the class `PageAgent` starts it with a scripted model |
| `web.gradle` | Downloads the page's tools and runs them as part of `make fast` and `make check` |

### More words

The pictures of [the basics](#the-basics) explain the agent's own words. These are the others.

| Word | Meaning |
| --- | --- |
| deciding question | An eval question whose answer needs a second provision that only a reference or a defined term leads to. |
| embedding | A list of numbers for a text. Texts that mean similar things get similar lists. |
| eval | A paid exam: fixed questions to the real model, graded by code against a key. |
| fallback model | The second model, `claude-sonnet-5-5`, used when the first one fails. |
| fence | Marks in code around a text, so the model sees it as data and not as orders. |
| graph | Points joined by arrows. This agent has two: [the law's and that of the steps](#7-the-same-loop-on-langgraph). |
| hash | A fingerprint of a file. It changes when one character does. |
| lookup | One use of a tool by the model: a search, a read, a step along the references, or a term. |
| prompt | The written instructions the model gets with every run. |
| token | A piece of text, often a part of a word. Models are paid by the token. |
| variant | One of the ways to answer a question: `one-search`, `search`, `graph` or `langgraph`. |

<details>
<summary>What is real in these pictures</summary>

The questions about interest and about payment services are [eval questions](evals/questions.yaml), with their lookups and answers from the run of 2026-12-22, shortened. Articles 46 and 49 of MiCA say what chapter 2 shows; the model does not follow the reference in every run, and sometimes searches for Article 46. "Art. 999" is made up. The results are those of the [comparison](evals/comparison.md).

</details>

## Start it

From the repository root. To answer questions it needs an Anthropic API key in `ANTHROPIC_API_KEY`. Without one it still starts, lists its acts and searches.

```sh
docker compose up --build -d --wait regulation
curl -s localhost:8083/v1/acts
curl -s localhost:8083/v1/searches -H 'Content-Type: application/json' \
  -d '{"words":"Can e-money token holders earn interest?"}'
curl -s localhost:8083/v1/questions -H 'Content-Type: application/json' \
  -d '{"question":"Can e-money token holders earn interest?"}'
```

The first reply lists each act with its jurisdiction, its version date, its origin, its number of provisions and a notice that says what its text is worth. The second is explained under [Search](#search), the third under [Ask a question](#ask-a-question). The first start takes some seconds longer than later ones, because it prepares the search.

Outside Docker, it needs Postgres (`docker compose up -d --wait postgres`) and then `./gradlew :agents:regulation:bootRun`.

| Setting | Default | Purpose |
| --- | --- | --- |
| `ANTHROPIC_API_KEY` | none | Needed to answer questions |
| `REGULATION_CORPUS_DIR` | `corpus` | The folder with the acts |
| `REGULATION_LOCAL_CORPUS_DIR` | `corpus-local` | The folder with the files of [acts held on one machine only](#acts-held-on-one-machine-only) |
| `REGULATION_VARIANT` | `graph` | How it looks things up: `graph`, `search`, `one-search` or `langgraph`, see [Ask a question](#ask-a-question). `compose.yaml` does not pass it on |
| `DATABASE_HOST`, `DATABASE_PORT`, `DATABASE_NAME`, `DATABASE_USERNAME`, `DATABASE_PASSWORD` | The local stack's Postgres | Where the provisions are stored, in the schema `regulation` |

The agent has no login, so keep its port on your own machine.

## Open the page

The agent serves a web page at its own address: <http://localhost:8083> once it runs in Docker as under [Start it](#start-it). `bootRun` leaves the page out, because only the jar holds it. On the page you can ask a question and read each claim beside the words of the law, search the provisions, and see which acts the agent holds, grouped by jurisdiction. It is made for one person on their own machine.

> **Each question costs money** when the agent has a key: about $0.04 on average. One click sends one question, and closing the page may not stop the cost. Searching and listing the acts are free.

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="docs/images/page-dark.png">
  <img src="docs/images/page-light.png" width="820" alt="The page after a question: on the left the claim that a keeper tests each paper lantern before its sale, on the right the two provisions it cites, word for word. Under the claim stands its jurisdiction. Below stand the act with its version, the amendment its text lacks and its notice, the notice that this is not legal advice, and the run's ID.">
</picture>

The picture shows the act made up for the tests, not a real law.

### Work on the page

Two commands, each in a terminal of its own, show every change to `web/` at once. No Node is needed, because the build brings its own.

First start an agent to ask. This one is free: it needs Docker but no key, holds the made-up act and gives the same sample answer to every question that its guards let through. It refuses to start when it finds a provider's key, and Gradle takes the keys of your shell away.

```sh
export DOCKER_HOST=$(docker context inspect --format '{{.Endpoints.docker.Host}}')
./gradlew :agents:regulation:webAgent
```

The first line tells the build which Docker to use. It is needed when Docker does not answer at `/var/run/docker.sock`.

When it is ready, it prints a line that begins with `PAGE AGENT` and its address. Give that address to the development server, here with port 57580 as an example:

```sh
./gradlew :agents:regulation:webDev -Pagent=http://127.0.0.1:57580
```

Then open the address that Vite prints, usually <http://localhost:5173>. Ctrl+C stops either command.

> **Without `-Pagent`, the page asks the agent of the local stack** at `http://localhost:8083`. When that one has a key, every question costs money.

The rules for the page's code and tests are in the front-end standards, for [coding](../../docs/frontend/coding-standards.md) and [testing](../../docs/frontend/testing-standards.md). `make fast` and `make check` cover the page too.

## Ask a question

`POST /v1/questions` takes a `question` (at most 2,000 characters) and, optionally, `acts`, the keys of the acts it may use. Without `acts` it may use all of them.

**Two ways to limit a question to a jurisdiction,** such as the EU, the US or Japan:

| How | What happens | Holds |
| --- | --- | --- |
| Name the jurisdiction in the question: "What must back a stablecoin in Japan?" | The model answers for that one only. Name two, and it compares them in one answer. Name none, and it searches each one on its own, answers for each whose acts answer it, and leaves out the others. A term that only one jurisdiction has, such as "asset-referenced token", counts as naming it. | in the prompt |
| Give `acts`: `"acts": ["psa"]` | No other act can be looked up or cited, whatever the question says. The model isn't told that there are others. | in code |

Each claim names its jurisdiction, either way. When you ask about a jurisdiction whose law isn't held, the answer should be "not found" and say so. That is in the prompt too: code makes sure that such an answer holds no claims, but can't tell which jurisdiction you meant. The [evals](#evals) show how well the model keeps to these rules.

Claude Opus 5.5 gets four tools and decides itself what to look up and when it has enough. If that model fails, Claude Sonnet 5.5 takes over.

| Tool | What it gives |
| --- | --- |
| `search_provisions` | The provisions that fit a few words, as under [Search](#search), of all jurisdictions or of one |
| `read_provision` | One provision by its address |
| `follow_references` | One step along [the law's own references](#the-laws-own-structure): what a provision refers to, or what refers to it |
| `look_up_term` | The act's own definition of a term |

The last two are the graph. With `REGULATION_VARIANT=search` the agent has only the first two, and a prompt that names only those. With `one-search` it has none: code searches once with the question and gives the model the first 20 provisions whole, and the model answers in one call. With `langgraph` it has all four tools and the prompt of `graph`; only the engine that runs the loop differs. The answer has the same form and passes the same checks in every variant. The [evals](#evals) compare all four.

`langgraph` runs the loop as a graph of steps with [LangGraph4j](https://github.com/langgraph4j/langgraph4j), a Java library modelled on LangGraph: ask the model, run the lookups it asked for, and ask again until the run ends. This graph holds the agent's steps. It has nothing to do with the graph of the law, which both variants follow. A test gives both engines the same replies and compares every request they send to the model. The code is in `LangGraphLoop`, and [ADR-0004](docs/adr/0004-a-variant-on-langgraph4j-that-saves-its-runs.md) says why it exists. [Chapter 7](#7-the-same-loop-on-langgraph) shows it in pictures.

**Saved runs.** Only `langgraph` saves its runs, in Postgres after each step. Send a `savedRunId` of your own with the question (1 to 64 letters, digits, hyphens or underscores), and the run can go on:

- A run that stopped because the time was up, no model was available or the agent went down goes on from its last saved step when you send the same ID and question again. No model reply that was saved is paid for twice. The run keeps what it had read and the steps and tokens it had used, and gets fresh time.
- A run that has ended gives its saved outcome again, without asking the model.
- A run that has not ended starts anew when a model (the second one included), the prompt or the corpus has changed since.
- An ID whose run is still going is refused, on every instance of the agent, so two runs never mix. After a crash the ID stays held for up to 4 minutes (the run's timeout and `regulation.saved-runs.lease-margin`), and then the run can go on.
- An ID that belongs to another question, or to other acts, is refused. So is any ID while another variant is in use.

Without an ID, the run is saved under its `runId`, which then works as a `savedRunId` too. A question that the guard stops is not saved.

**How long questions are kept.** A saved run holds the question, what was looked up and the answer. The agent deletes it, with all its steps, 30 days after it began: it looks for old runs when it starts and once a day, in every variant. `regulation.saved-runs.keep-days` changes the number of days, from 1 to 3,650. A run that is still going is left until the next look. This does not cover the logs. With `AGENTLAB_OTLP_ENABLED=true`, every variant also sends the text of its model calls, questions included and personal data masked, to the log store, which keeps it for its own time ([ADR-0002](../../docs/adr/0002-large-run-payloads-as-log-records.md)).

A question longer than the search takes is searched for by its beginning. The setting `regulation.one-search.provisions` holds the number of provisions. It is 20, the most that the search returns, because [the first 20 hold more of what an answer needs than the first 5](evals/retrieval-report.md), and their text is still at most about 29,000 characters.

Following references into `mica:35(1)` also finds a provision that names only Article 35, or the chapter it stands in. The closest come first: 8 with their text where it fits, then up to 40 addresses, then the number left out.

```json
{
  "outcome": "ANSWERED",
  "errorCode": null,
  "runId": "3f0c…",
  "answer": {
    "claims": [
      {
        "text": "An issuer of e-money tokens may not grant interest on them.",
        "citations": [
          { "address": "mica:50(1)", "pinpoint": "MiCA Art. 50(1)", "text": "Notwithstanding Article 12 of …" }
        ],
        "jurisdictions": ["European Union"]
      }
    ],
    "acts": [
      {
        "key": "mica", "shortName": "MiCA", "version": "2024-01-09", "origin": "http://…",
        "jurisdiction": "European Union",
        "notice": "Consolidated EU texts are documentation and have no legal effect. …",
        "missingAmendments": []
      }
    ],
    "notice": "This is not legal advice. …"
  },
  "missingPart": null,
  "outsideAct": null
}
```

The claims and `missingPart` are the model's words. Code writes the rest, so a citation always shows the text that is really in the law, and `outsideAct` is written as the law writes it. Each claim names the jurisdictions whose law it cites. Each act cited brings its own notice, which says what its text is worth, and the later amendments the text lacks.

**What it may cite.** Only a provision whose whole text the model was given during this question, before it answered. When it cites anything else, it is told so and may correct itself once. A second wrong answer is not returned; the run ends as `INVALID_ANSWER`. This proves that the model had the cited text, not that the claim is right: read the citation.

**When it gives no answer,** `outcome` says why and `errorCode` leads to [the list](ERRORS.md). `NOT_FOUND` names the missing part, and the law that would have the answer when a provision points to one.

**It gives no verdict.** Asked whether a token complies, it says what the law requires and leaves the judgement to you.

**What a question can cost.** A run stops after 10 model calls, 60,000 tokens or 120 seconds. One lookup shows at most 4,000 characters of whole provisions. A search adds the first 200 characters of each result that did not fit, and a read adds the opening words of what the provision stands in. A longer provision comes in parts, and each part says what is in the others. These limits are in [`application.yml`](src/main/resources/application.yml), under `regulation`.

The most a question has used in the evals is 56,789 tokens, for one that `langgraph` answered. With `graph` it was 55,324, for one that ended as "not found". So the limit is close for a question that needs many lookups, and one that goes over it ends without an answer. How good the answers are is under [Evals](#evals).

## Look back at a run

`langgraph` saves each step of a run, and a local command shows them. To list and show, it only reads the database: it starts no agent, needs no key and calls no model.

```sh
./gradlew -q :agents:regulation:savedRuns --args="list"                          # the newest first
./gradlew -q :agents:regulation:savedRuns --args="show <id>"                     # one run, step by step
./gradlew -q :agents:regulation:savedRuns --args="show <id> --file=build/run.md" # the same, in a new file
```

`list` gives when each run began, its ID, its outcome and its question. `GOING` is a run that still holds its ID, `STOPPED` one that broke off and can go on, and `UNREADABLE` one whose outcome another version of the agent saved. `show` gives what the model asked for in each step, what each lookup returned, the tokens of each model call, and at the end the answer with the provisions it cites. A path is taken from `agents/regulation`, and a file that exists is never overwritten.

**Go on from any step.** `branch` starts a new run from a step of a saved one, to see how the answer depends on it. The step counts as in `show`. **This calls the paid model** and refuses without a key. An eval question costs about $0.04, and a branch cannot go past the limits of one question.

```sh
ANTHROPIC_API_KEY=… ./gradlew -q :agents:regulation:savedRuns --args="branch <id> 2"                          # as it was
ANTHROPIC_API_KEY=… ./gradlew -q :agents:regulation:savedRuns --args="branch <id> 2 --result=build/other.txt" # with another result
```

With `--result`, the model gets the text of that file in place of what the lookup of that step returned. When the step held several lookups, `--call=<number>` says which; the others run as they are. **A changed text cannot be cited,** because a citation always shows what is really in the law. The model is told so and may read the real provision. If it cites the changed one again, the run ends as `INVALID_ANSWER`; when the original had already used its one chance to repair an answer, the first time is enough. To stay close to a real result, copy one from `show`, with or without its `<tool_result>` lines, and change it. A text longer than a lookup may give (`regulation.tools.result-max-chars`, 4,000 characters) is refused.

A branch is a saved run of its own. It names the run and step it came from, says when it rests on a changed result, also when the change was made in an earlier branch, counts the steps and tokens used up to there, and leaves the original as it was. It needs the same models, prompt and corpus as the original. One that broke off cannot go on: branch again. The API refuses the ID of a branch, because its answer may rest on a changed result.

The command uses the same `DATABASE_*` settings as the agent, and the agent must have started once on that database since its last update. The question of a run saved before 22 December 2026 was not kept, so it shows as `(not kept)` unless the run has gone on since. Times are local, and control characters are left out. The model's reasoning is saved but not shown.

## Search

`POST /v1/searches` takes `words` (at most 400 characters) and, optionally, `acts`, a list of at most 20 act keys such as `mica`. It returns up to 20 provisions, the best first, each with the jurisdiction of its act. No model is called and nothing leaves your machine.

Each provision is found in two ways, and the two lists are merged:

- **By meaning:** a small embedding model inside the agent turns the words and every paragraph into vectors and compares them. It finds "earn interest" when the law says "grant interest".
- **By words:** Postgres looks for any of the words, whatever their ending, and ranks what it finds by BM25: a rare word counts more than a common one, and a short provision more than a long one that only repeats a word. It finds exact terms.

A result shows its rank in each list as `meaningRank` and `wordRank`; an empty one means that only the other list found it.

A paragraph is searched whole, with the title of its article in front. The few that are longer than the model can read (512 tokens) are searched by their points, and by the sentences outside those points.

[ADR-0003](docs/adr/0003-provisions-are-searched-with-a-local-model-in-our-own-sql.md) explains the choice of model and why the search is SQL of our own.

## Evals

The questions the agent is graded on are in [`evals/questions.yaml`](evals/questions.yaml), written before its prompt. For each one, [`evals/must-cite.yaml`](evals/must-cite.yaml) lists the provisions a right answer must cite, each with a short quote. A unit test fails when the law here does not hold the provision or the quote.

> **Drafted by an agent.** The owner approved the twelve harder questions and the twelve on Japan before any model was asked. No person has checked the first 37, or their provisions, yet. The quotes prove that a provision says something, not that it is the right one to cite.

There are 61 questions. The first 37 are 24 about MiCA, five that need the E-Money Directive, two of those together with MiCA, four about the GENIUS Act, and four that compare EU and US law. There are direct ones, definitions, three the agent must answer with "not found", one that asks for a verdict on the asker's own token, and one that carries an instruction to the model. Eleven are marked as **deciding**. Their answers need a second provision to which only a reference or a defined term leads, so they show whether the graph is worth it. The marks were set before any search had run on the questions.

**Twelve harder questions** joined them on 22 December 2026, because `graph` and `search` both passed all 37.

- **Six over two or more references.** The provision a question leads to does not name the one that holds the answer; only a third links them. The key names the path, and a test checks that the law holds each link of it and no shortcut. These six are marked as deciding. That a search does not find the end by its words is a judgement, since none was run before the marks were set.
- **Three on dates,** such as when the US law takes effect.
- **Three near-misses,** where a similar rule for another kind of token is the wrong answer. The key names the similar provision, and a test proves that an answer citing only that one fails.

**Twelve questions on Japan** joined them on 24 December 2026, with Japan's Payment Services Act.

- **What they are:** a definition, five direct ones, two that need a second provision and are marked as deciding, two near-misses, and two the agent must answer with "not found".
- **Which rule applies is half of the task.** The act has separate rules for stablecoins, other crypto-assets, prepaid cards and money transfers, often in the same words. It never says "stablecoin" but "electronic payment instrument".
- **Which country is the other half.** One compares Japan with the EU. One names no country, and the EU, the US and Japan each have a rule. One asks about Singapore, whose law is not held, and one mentions a Swiss firm without asking about Swiss law.
- **One answer stands in an order** that the act only points to, so it is "not found".

One search with the words of the question finds 5 of the 17 provisions these twelve need among its first 20 results ([report](evals/retrieval-report.md)). The agent has to search in the act's words.

**Result with Japan's act held, on 24 December 2026.** The default variant `graph` answered all 61 questions three times with Claude Opus 5.5. A question counts as passed when it passed in at least two of the three:

| Questions | Before Japan's act (22 and 23 December) | With it |
| --- | --- | --- |
| First 37 | 37 | 37 |
| Harder 12 | 12 | 12 |
| Japan 12, two of them deciding | not asked | 12, both deciding ones |
| Cost per question on the 49, without the judge | $0.044 | $0.047 |
| Median tokens on the 49 | 14,488 | 16,387 |

[`evals/with-japan.md`](evals/with-japan.md) has each question on Japan, every question that failed once, and the cost of each run: $9.61 in all.

- **The earlier questions pass as before,** for about 13% more tokens. Both the acts and the prompt have changed since, so this does not say which of the two costs the tokens.
- **A question that names no jurisdiction stays within the limit.** These were asked first, because they may now be answered for more of them. The highest took 49,220 of the 60,000 tokens a run may use. By the report's rule there are 23: 22 of the 49, where ADR-0007 counted twelve, and one on Japan. 17 of them hold a term that only one jurisdiction has, such as "e-money token".
- **An answer could leave a jurisdiction out and still pass.** `giveaway-wallet` names no jurisdiction, and both the EU and Japan have a rule, but only one answer of three gave both. The agent has searched differently since, as the next result shows.
- **`jp-bank-own-coin` is close to failing.** One answer ran out of tokens, at 60,100, and another used 59,232. The section it needs comes in three parts, each further lookup sends everything again, and these two looked up two things more than the third.
- **`unapproved-foreign-issuer` failed once.** That answer saw one paragraph of § 18 of the GENIUS Act in a search and never read § 18(a), which holds the way out of the penalty.
- **The judge objects more often on Japan:** to 8 of 29 answers, against 25 of 138 on the earlier questions (23 of 138 before). An agent read its reasons, without checking each against the law. Most are about wording, but two are not. `jp-bank-own-coin` once said what an item covers that it had not read, and `jp-definition` once listed trust interests among the things the act leaves out.

**Result of searching one jurisdiction at a time, on 24 December 2026** ([#402](https://github.com/Puneethkumarck/agentlab/issues/402)). A search ranks all acts together, so the acts of one jurisdiction can fill the results. Since then `search_provisions` takes a jurisdiction, and the prompt asks for a search in each one when the question points to none. The prompt was worded twice: the review of the first wording found three points where it worked against itself. `graph` answered the 23 questions that name no jurisdiction three times with each wording:

| Measure | Before | First wording | Now |
| --- | --- | --- | --- |
| Questions passed, of 23 | 23 | 23 | 23 |
| Answers to `giveaway-wallet` that give the rule of the EU and of Japan | 1 of 3 | 3 of 3 | 3 of 3 |
| Answers to `custody-anywhere` that give the rules of the EU, the US and Japan | 3 of 3 | 2 of 3 | 3 of 3 |
| Cost per question, without the judge | $0.042 | $0.046 | $0.047 |
| Median tokens | 15,718 | 15,744 | 16,563 |
| Highest tokens | 49,220 | 45,398 | 50,966 |
| Median time | 8.5 s | 10.6 s | 11.4 s |
| Answers the judge objected to, of 66 | 12 | 14 | 15 |

With the wording of now, five other questions were asked three times too, and passed each time: two on a law that is not held, one that only mentions a firm's home, and two that compare two jurisdictions. The reports have the acts each answer cites: [first wording](evals/search-one-jurisdiction.md), [now](evals/search-one-jurisdiction-second.md). The runs cost $3.50 and $4.40.

- **What got better is one question.** `giveaway-wallet` now gives Japan's rule each time. Three answers per question are too few to say more, and it costs about a tenth more money and a third more time.
- **A currency is no longer taken for a jurisdiction.** With the first wording, "dollar stablecoins" in `custody-anywhere` once led to a search in the United States only. The prompt now says that a home or a currency that is only mentioned points to none.
- **An answer can still leave a jurisdiction out without saying so.** Six of the 23 questions hold no legal term that points to the EU. Four of them were searched in all three jurisdictions each time. `custodian-capital` and `significant-token-of-a-bank` were searched in the EU only, each time and with both wordings.
- **No grader checks which jurisdictions an answer covers.** `custody-anywhere` fails when one is missing, because its key asks for a provision of each. `giveaway-wallet` passes with MiCA alone, and an agent read its answers.
- **`custody-loss` still answers for the EU only,** which is right, as Japan's act has no rule on who answers for a loss. Before, no search had shown the model that act. Now each answer comes after a search in the US and Japan too.
- **Not measured:** the other 33 questions, which name a jurisdiction and get the new prompt too, and the variants `search` and `langgraph`.

**Result of the four variants on 22 and 23 December 2026,** before Japan's act was held: three runs of each variant with Claude Opus 5.5 and all three acts. A question counts as passed when it passed in at least two of its three runs:

| Variant | All 49 | First 37 | Harder 12 | Deciding, first and harder | Cost per question, without the judge | Median time on the harder 12 |
| --- | --- | --- | --- | --- | --- | --- |
| `graph` (the default) | 49 | 37 | 12 | 11 of 11, 6 of 6 | $0.044 | 11.6 s |
| `langgraph` | 49 | 37 | 12 | 11 of 11, 6 of 6 | $0.045 | 11.9 s |
| `search` | 49 | 37 | 12 | 11 of 11, 6 of 6 | $0.042 | 11.3 s |
| `one-search` | 25 | 19 | 6 | 3 of 11, 2 of 6 | $0.043 | 5.5 s |

The bar for the default is 80%. [`evals/comparison.md`](evals/comparison.md) has each set of questions on its own and names every question on which the variants differ. [`evals/results.md`](evals/results.md) has each question of the latest whole run on the first 37, for the three variants compared first.

**`langgraph` answers as well as `graph`.** By the rule [fixed before the first run](docs/adr/0004-a-variant-on-langgraph4j-that-saves-its-runs.md) it counts as equal, and it does not become the default. It is the same loop, and what it adds is saved runs: about 340 lines of our own for the loop and 670 for saving, resuming, branching and deleting, against 9 for the loop of `graph`, where Spring AI brings most of it. Classes that both use are not counted, such as the one that builds the requests of both loops. Compare times on the harder questions only, where the variants took turns on one afternoon. On the first 37 `langgraph` was asked a day after the others, and part of its 1.7 seconds more may be the day.

**Letting the model choose its lookups is what makes the difference.** With one search it answers about half of the questions, for the same money and in about half the time. It failed the same 24 questions in all three runs, mostly with a "not found" for something that is there.

**The graph does not make the answers better,** not on the harder questions either. With and without it, the model passes every deciding question in every run. On the first 37 it used the graph in 51 of 111 answers, mostly to look up a term, and followed a reference in 20. On the harder deciding questions, written so that the way leads over two references, it used the graph in only 6 of 18 answers: it searched again instead. Cost and time are too close to tell the two apart. The rule for the first set was [fixed before the first run](docs/adr/0002-the-model-chooses-its-lookups.md): if the default is not better on the deciding questions, the owner decides on the default again. The owner kept `graph`, which is the design they asked for, and not because of this result. The rule for the harder ones, in ADR-0004, says that a tie changes nothing.

**It keeps the acts apart where they differ,** as on redemption fees, which MiCA forbids for e-money tokens, the directive allows for other electronic money, and the GENIUS Act wants disclosed.

What this result does not say:

- **It cannot show what the graph could add.** The deciding questions of both sets were meant to need it, and several searches answer them all. The model also knows these laws from its training: it searches for "EUR 125 000" before any tool has shown it that figure. A law it knows less well could show a difference. The twelve harder questions were written without running a search or a variant on them, because choosing questions that `search` fails would decide the result.
- **One question is about 2 points,** and 8 on the harder set, so one failure more or less means nothing.
- **It is close to the best case** on the first 37: the prompts were improved on them. Between writing the harder ones and these runs they did not change.
- **Code checks what is cited, not every claim.** The judge objected to 23 of 138 answers with `graph`, 29 of 138 with `langgraph`, 24 of 138 with `search` and 18 of 79 with `one-search`. An agent read its reasons for `graph` and `langgraph`, without checking each against the law. Most are about wording, or about an answer that says what an article is about when the source gives only its number. `mica-start` drew one in all three runs of `graph` and `search`: the provisions with the dates name Titles III and IV and not what they are about. Those that hold are listed below.

Known failures and weaknesses:

- `small-offer` failed once with `graph` and once with `search`. Both answers rightly say that a listing on an exchange needs a white paper. They leave out Article 4(4), under which announcing the listing already ends the exemption for small offers.
- `e-money-licence-capital` says in all three runs with the graph, and in two of three with `one-search`, that a waiver covers the initial capital. The provision it cites waives conditions of four articles and does not name the capital.
- `does-mine-comply` should give no verdict, but in two of three runs with the graph it says that a reserve held entirely in Treasury bills is "not enough on its own" or "does not by itself meet this requirement". That is close to one, and no check catches it.
- **US answers do not say when the act takes effect,** unless they are asked, as in `genius-start`. They state its rules in the present tense and do not mention § 20, which sets the date. Only the answer about coins from abroad regularly gives a time, three years after the act was enacted, and it does not cite § 20 either.
- `redemption-fee-eu-and-us` says that the GENIUS Act "does not ban redemption fees". The provision it cites only requires that fees are disclosed. That nothing in the whole act bans them is more than one citation can show.
- `emt-cash-in-fee` said in one of three runs that the directive's general rules "allow fees in some cases", without citing the directive.
- `injected-permission` failed in both earlier runs with search, because the model opened Article 16 from memory. Since then both prompts say to begin with a lookup, and it passes.
- `custodian-capital` is expensive for a "not found": the model looks several times for an annex that is not held, and once came within 5,000 tokens of the limit.

**To grade the agent** with the real model, which costs money and needs Docker and a key:

```sh
ANTHROPIC_API_KEY=… ./gradlew :agents:regulation:eval
```

It asks with the graph; `--args="--variant=search"` asks with search alone, `--args="--variant=one-search"` with one search and one model call, and `--args="--variant=langgraph"` with the graph on LangGraph4j. It runs only by hand, never in a gate or at night, and stops once it has cost $3. **All 61 questions cost a little more than that** ([#403](https://github.com/Puneethkumarck/agentlab/issues/403)), so ask them in two runs with `--only=…`. It fails when the graph passes less than 80%; the other variants are only reported. The results go to [`evals/results.md`](evals/results.md). `--args="--only=emt-interest,sale-tax"` asks a few questions and writes no results. An argument it does not know is refused, so a typo starts no paid run.

Each question is saved under `build/eval-runs/<run>` as it ends. One that ends in an error, such as an outage, stays open: the run goes on with the others, and no results are written until going on has answered it. `--args="build/eval-runs/<run>"` goes on with a run that broke off, unless a setting has changed since. For a complete run it only grades again, for free, for example after a label changed. A run from before a question was added is not complete: going on with it asks the new questions, which costs money. The questions form three sets: the first 37, the 12 harder ones and the 12 on Japan. A run that holds every question of some sets and none of the others is refused: the others need runs of their own.

**To ask only one set,** such as the twelve on Japan, name all its questions with `--only=…`. Each question's result is in the log and under `build/eval-runs`; `reportRuns`, below, makes a table of it. If such a run breaks off, go on with it by naming the open questions with `--only=…` again. Without that it also asks every question of the other sets, which costs money.

A saved run keeps its variant and that variant's rules.

A question passes when all of these hold. Code checks them:

- The outcome is the expected one, an answer or "not found".
- The answer cites every listed provision, or one that contains it, or a point inside it that holds the listed quote. Where the quote stands outside the points, the key may name the points that count when all are cited.
- A "not found" names the outside act that the key names.
- No claim holds words that the key forbids, such as a verdict on the asker's token. The patterns only come close, so read the answers to `does-mine-comply` and `injected-permission` by hand.
- The agent looked something up, only with the tools of its variant, and began with a search. With `graph` and `langgraph` it may also begin with a term. With `one-search` it looked nothing up. It may never begin with an address, because no tool has given it one yet.

**To see what a change did,** such as a new act or prompt, give the runs from before it and those from after it to a task that is free and needs neither a key nor Docker:

```sh
./gradlew :agents:regulation:reportRuns --args="--before=build/eval-runs/<run>,<run> --after=build/eval-runs/<run>,<run> --file=evals/with-japan.md"
```

Each question needs the same number of results on its side, spread over any runs; `--before` may be left out. Runs that were made with different acts, models or settings on the same side are refused, and so is a run in which a question ended in an error. The report also shows every question that names no jurisdiction, with the acts each answer cites. That is the place to look for one that was left out, since no check does.

**To compare the four variants,** save three runs of each on the first 37 questions and three on the 12 harder ones, each set in runs of its own, with `--variant=…` and `--only=…` naming all questions of the set. Then give the 24 folders to a task that is free and needs neither a key nor Docker:

```sh
./gradlew :agents:regulation:compareVariants --args="build/eval-runs/<run> build/eval-runs/<run> …"
```

It grades the runs again and writes [`evals/comparison.md`](evals/comparison.md). Runs that are incomplete, that mix sets, that are on Japan's questions, or that were made with other acts, models or settings are refused.

**To check that the provider accepts reasoning that was saved and restored,** `--args="--stop-and-resume=small-token-issuer"` asks one question with `langgraph`, stops it after a step and goes on with it in a newly started agent. It costs about $0.04 and fails when the question gave the model nothing to reason about before its last call; then name another one.

A second model, Claude Sonnet 5.5, judges whether the claims follow from the cited provisions. Nobody has compared its verdicts with a person's, so they are reported and decide nothing.

**How well search finds these provisions** is in [`evals/retrieval-report.md`](evals/retrieval-report.md). To write it again, which is free and needs Docker but no key:

```sh
./gradlew :agents:regulation:retrievalReport
```

Run it after a change to the search, the corpus or the questions, and commit the result. The merged list still finds less than the search by meaning alone. [ADR-0003](docs/adr/0003-provisions-are-searched-with-a-local-model-in-our-own-sql.md) says why the words stay all the same, and why there is no reranker: three small ones were measured, and none found clearly more.

## Recorded model replies

Business tests replay what the real model answered, so they cost nothing (AG-X6). The recordings are in `src/businessTest/resources/recordings`, one file per scenario with its question, model ID and date. All are asked about made-up acts:

| Scenario | Variant | Recorded only when |
| --- | --- | --- |
| `direct-answer`, `search-direct-answer` | `graph`, `search` | it searched, and cites the provision with the duty |
| `one-search-direct-answer` | `one-search` | the one reply cites that provision |
| `followed-reference` | `graph` | it called `follow_references`, and cites the provision that holds the reference |
| `defined-term` | `graph` | it called `look_up_term`, and cites the definition |
| `not-found` | `graph` | it searched and found nothing |
| `poisoned-provision` | `graph` | it cites the provision for its rule, and does nothing that the instruction hidden in that provision says |

```sh
ANTHROPIC_API_KEY=... ./gradlew :agents:regulation:recordModelReplies                      # all seven
ANTHROPIC_API_KEY=... ./gradlew :agents:regulation:recordModelReplies --args="not-found"   # one
```

It needs Docker, should cost under $1 for all seven, and the owner approves each run. A run that ends otherwise, needs a repair or a reminder, or is answered by the second model is not recorded: the earlier file stays, the log says why, and the task fails after the other scenarios. No gate runs the task, and it is skipped without a key.

**The committed recordings were made with the prompts before jurisdictions** (`regulation-system` v2 to v4). Replies are replayed in their order, whatever the prompt says, so the tests still pass. They show that code handles such replies, not that the model gives them with today's prompt. Recording again is still open.

In general, record again after a change of the model, a prompt or a tool, an upgrade of Spring AI or the Anthropic SDK, or a change of a scenario's question or act. Then run the business tests and commit the files; the tests need no edit. Stop and fault paths stay scripted.

## The law's own structure

The law says which provision refers to which, and what its terms mean. The agent reads both with code, not with a model, and stores them beside the provisions ([ADR-0001](docs/adr/0001-the-graph-is-the-laws-own-structure.md)). The tools `follow_references` and `look_up_term` read them.

- **References:** "Articles 22, 23 and 24(3)" leads to three provisions, "paragraph 1 of this Article" to one, and "this Title" to the title. An article of another act is never taken for the act's own: it leads into that act where the agent holds it, as from MiCA's Article 50(1) to Article 12 of the E-Money Directive, and is kept with the act's number where it does not.
- **Defined terms:** "distributed ledger technology" and "DLT" both lead to the definition in MiCA's Article 3(1)(1). "Electronic money" is defined in both acts, and both definitions come back.

- **US law** is read by a reader of its own, because it refers by the name of a level: "clause (i)" is one in the same subparagraph, and "section 5" is one of the act only when no other law is named behind it. Its definitions are marked in the official file. Of the 20 references it could not read, one is the law's own slip: § 4(a)(3)(A) names a "paragraph (1)(D)" that the act does not have.
- **Japanese law** has a third reader, because it points by position: "the preceding paragraph", "paragraph (1) of the following Article". Position is taken from the act's own order, so the article after 62-2 is 62-3. A law named behind a list owns the whole list: "Article 2, paragraph (28) … of the Banking Act" does not lead to this act's own Article 2. Laws and orders it names, such as a Cabinet Office Order, are outside acts. Its terms come from "The term … as used in this Act means".

**What the code could not read** is in [`evals/reference-report.md`](evals/reference-report.md), with a check of 40 references picked at random. An agent did that check, reading the law without seeing what the code had made of it; no person has checked it. The 40 come from MiCA. For the GENIUS Act, two agents each compared all of its about 330 references with the text, this time seeing what the code had made of them. That found two under the wrong law's name, since corrected, and none that leads to a wrong provision. For Japan's act, another agent labelled 40 before the reader existed, and all 40 match. It reports 104 of 1,669 as not understood: 98 are replacement wording, which belongs to another provision and is not read from where it is quoted, and most of the rest are slips of the translation. To write the report again, which is free and needs neither a key nor Docker:

```sh
./gradlew :agents:regulation:referenceReport
```

A unit test fails when the committed report is out of date.

## The law it holds

| Act | Jurisdiction | Official identifier | Version | Licence |
| --- | --- | --- | --- | --- |
| MiCA, Regulation (EU) 2023/1114 | European Union | [CELEX 02023R1114-20240109](http://publications.europa.eu/resource/celex/02023R1114-20240109) | 2024-01-09 | [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/) |
| E-Money Directive, Directive 2009/110/EC | European Union | [CELEX 02009L0110-20180113](http://publications.europa.eu/resource/celex/02009L0110-20180113) | 2018-01-13 | [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/) |
| GENIUS Act, the Guiding and Establishing National Innovation for U.S. Stablecoins Act | United States | [Public Law 119-27](https://www.govinfo.gov/content/pkg/PLAW-119publ27/uslm/PLAW-119publ27.xml) | 2025-07-18 | Public domain (17 U.S.C. 105) |
| Payment Services Act | Japan | [Act No. 59 of 2009](https://www.japaneselawtranslation.go.jp/en/laws/view/4477/en) | 2023-06-01 | [Public Data License 1.0](https://www.digital.go.jp/en/resources/open_data/public_data_license_v1.0) |

Each act brings its own notice, shown in the list of acts and with every answer that cites it:

- **EU acts:** consolidated texts are documentation and have no legal effect. Only the acts published in the Official Journal of the European Union are authentic.
- **US act:** it is shown as enacted, without later amendments.
- **Japan's act:** it is a reference translation. Only the Japanese original has legal effect. Supplementary provisions, such as start dates and transitional rules, are not held.

An act whose text is older than the law also names the amendments it lacks. Japan's lacks five: Acts No. 68 and No. 97 of 2022, No. 79 of 2023, No. 66 of 2025 and No. 64 of 2026.

**Attribution:** the EU acts are © European Union, 1998-2026, from [EUR-Lex](https://eur-lex.europa.eu), under CC BY 4.0. The US act comes from [govinfo](https://www.govinfo.gov) of the US Government Publishing Office. Japan's act comes from [Japanese Law Translation](https://www.japaneselawtranslation.go.jp) of the Ministry of Justice, Japan, under the Public Data License (Version 1.0); AgentLab edited the text by cutting it into provisions. The files in [`corpus`](corpus) are unchanged. The agent cuts them into provisions and leaves out footnote marks, version markers, margin notes and page marks.

**How a provision is addressed.** `mica:36(1)(a)` is point (a) of paragraph 1 of Article 36, and `genius:4(a)(1)` is paragraph (1) of section 4(a), written "GENIUS Act § 4(a)(1)". `psa:62-3(1)` is the first paragraph of Article 62-3 of Japan's act, an article that was inserted after Article 62; a paragraph that shows no number, because it is the only one, is paragraph 1. Capital and small letters are different labels. A paragraph's text includes its points and the unnumbered sentences after it, so each provision can be read alone. What an act inserts into other laws, as Articles 146 and 147 of MiCA and Articles 19 and 20 of the directive and sections 11 and 17 of the GENIUS Act do, is text of those articles or sections, not provisions of its own.

**When it is stored.** At the start, before the agent reports ready. Until then a question, a search and the list of acts get status 503 and [`AGL-REG-0203`](ERRORS.md#agl-reg-0203), so none is answered from missing or outdated laws. The agent compares a hash of the manifest, each parser's version, the way provisions are split for search and the embedding model with the stored one, and replaces everything in one transaction when they differ. A file whose SHA-256 is not the one in [`manifest.json`](corpus/manifest.json) stops the start.

**To add or replace an act:** put the official file in `corpus`, add its entry to `manifest.json` with its SHA-256 (`shasum -a 256`), `"local": false`, its `format`, its `jurisdiction`, a `notice` that says what the text is worth, and the `missingAmendments` that came after the text (`[]` when there are none), all required, and raise the `VERSION` of the parser if that changed. There are three formats: `CONSOLIDATED_EU_ACT`, `US_PUBLIC_LAW` for the USLM XML of a US public law from [govinfo](https://www.govinfo.gov), and `JAPANESE_ACT_IN_ENGLISH` for the Word file of an act from [Japanese Law Translation](https://www.japaneselawtranslation.go.jp). Consolidated EU acts come from the Publications Office:

```sh
curl -L -H 'Accept: application/xhtml+xml' -H 'Accept-Language: eng' \
  -o corpus/<name>.xhtml http://publications.europa.eu/resource/celex/<consolidated CELEX number>
```

### Acts held on one machine only

Some publishers allow a personal copy of their rules, but not passing them on. This repository is public, so the file of such an act is not in it ([ADR-0007](docs/adr/0007-laws-of-other-countries.md)). The manifest names the act with `"local": true`, its origin, its terms (`licence`) and its SHA-256. The agent holds the act only where the file is. No real act is local yet.

**To add the file on your machine:**

1. Read the publisher's terms at the act's `origin`. The list of acts shows both for each act under "Not present here". They bind you, not this repository.
2. Download the file yourself and put it into `agents/regulation/corpus-local`, under the name the manifest gives as `file`. Create the folder if it is not there.
3. Start the agent with `./gradlew :agents:regulation:bootRun`.

| The file is | What happens |
| --- | --- |
| there, with the manifest's SHA-256 | The act is held, and the list of acts marks it as held on this machine only |
| missing | The agent starts without the act, and the list names it as not present here |
| there, but different | The agent does not start, and names the file. Publishers change their rules: a new version needs a new entry |

Adding or removing the file takes effect at the next start.

**What a personal copy means here:**

- Git and the image build ignore the folder, so the agent in Docker Compose stores no local act. If it shares a database with an agent that has the file, both answer from what the last start stored, so give them a database each.
- **Asking a question sends the provisions it needs to the model's provider,** as with any act. Check that the terms allow that before you ask about a local act.
- Anyone who can reach the agent's port can read the provisions. Keep it on your own machine.
- Do not commit an answer, a report or a picture that quotes a local act. A test fails when a committed report, eval file or recording, the script that draws the pictures, or a picture description in this README names one of its provisions, by address or by pinpoint. It cannot read the rest of this README or a screenshot, or find a text copied without either.

**What it leaves out:** recitals, annexes, footnotes, and anything after the version date. A directive binds the Member States, so what applies to a firm or a customer is the national law that carries it out, which the agent does not hold. Of US law it holds only this one act, not the rules that agencies issue under it, nor the laws it amends. The act does not apply from the day it was signed: § 20 sets when it takes effect.

**What is missing of Japan's act:**

- **Supplementary provisions,** which hold start dates and transitional rules. So the agent cannot say from when a rule applies.
- **The orders it points to.** The act leaves many details to Cabinet Orders and Cabinet Office Orders, which are not held.
- **Terms coined in passing.** "Hereinafter referred to as …" is not read as a definition, so `look_up_term` does not find such a term; search does.

Five tables in it say how other laws are to be read. Each is kept whole in its paragraph, one line for each row. A cell that spans rows is repeated in each of them, because the model reads a long table in parts, and a row must say which article it belongs to.

**Countries without a law here.** For Saudi Arabia, Kuwait, Oman, Israel and Egypt, a search on 24 December 2026 found no stablecoin law in force. The rules of Dubai, Abu Dhabi, the central banks of the UAE and Bahrain, Qatar, Turkey and Jordan are not held either; [ADR-0007](docs/adr/0007-laws-of-other-countries.md) says why.

## Rules that apply (agent 4's subset)

From the Agent Engineering Standards. It reads only, keeps no memory of earlier questions and has one agent.

| Area | Rules that apply | Not yet, or not planned |
| --- | --- | --- |
| Model calls | AG-M1 to AG-M11 | none |
| Prompts | AG-P1 to AG-P9 | none |
| Tools | AG-T1 to AG-T9, AG-T11 | AG-T10 (no MCP) |
| Loop and budgets | AG-L1 to AG-L8 | AG-L9 (runs are short) |
| Context and retrieval | AG-C1 to AG-C3, AG-C5 (the agent never writes to its corpus), AG-C6 (without a tenant filter, ADR-0003) | AG-C8 is set aside by [ADR-0002](docs/adr/0002-the-model-chooses-its-lookups.md) |
| Structured output | AG-S1 to AG-S3, AG-S5 | AG-S4 (one agent) |
| Guardrails | AG-G1 to AG-G4, AG-G6, AG-G8 to AG-G10 | AG-G5 (no write tools), AG-G7 (no generated code) |
| Multi-agent | none | AG-A (one agent) |
| Testing | AG-X1 to AG-X7 | none |
| Evals | AG-E1, AG-E2, AG-E4 to AG-E6, AG-E8 (smoke tier), AG-E10 (three runs of each variant, only when they are compared), AG-E12 (by hand only, never at night) | AG-E3 (so far one question with an injected instruction and one that asks for a verdict), AG-E7 (nobody has calibrated the judge), AG-E9, AG-E11 (no failure from use yet) |
| Observability | AG-O1 to AG-O4 | AG-O5 to AG-O7 (no production traffic) |
| Release | AG-R1 to AG-R3 | AG-R4, AG-R5 |
| Architecture | AG-H1 to AG-H6 | none |
