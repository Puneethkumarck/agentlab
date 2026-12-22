# Regulation assistant (agent 4)

The regulation assistant answers questions about stablecoin law. Every claim in an answer cites the exact provision that says so. When the law it holds does not answer the question, it says "not found" and names what is missing.

It holds three acts: **MiCA**, the EU regulation on markets in crypto-assets, the **E-Money Directive**, to which MiCA leaves some of the rules for e-money tokens, and the US **GENIUS Act** on payment stablecoins. So one question can be answered from EU and US law side by side. The acts are cut into 2,633 provisions: every article or section and every numbered or lettered part below it, each with its own address.

> **Not legal advice.** The EU texts here are consolidated versions. They are documentation and have no legal effect; only the acts published in the Official Journal of the European Union are authentic. The US act is the text as enacted on 18 July 2025, without any later amendment.

Its [words](CONTEXT.md), [error codes](ERRORS.md), [threat model](THREAT-MODEL.md) and [decisions](docs/adr) have their own pages.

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

The first reply lists each act with its version date, its origin and its number of provisions. The second is explained under [Search](#search), the third under [Ask a question](#ask-a-question). The first start takes some seconds longer than later ones, because it prepares the search.

Outside Docker, it needs Postgres (`docker compose up -d --wait postgres`) and then `./gradlew :agents:regulation:bootRun`.

| Setting | Default | Purpose |
| --- | --- | --- |
| `ANTHROPIC_API_KEY` | none | Needed to answer questions |
| `REGULATION_CORPUS_DIR` | `corpus` | The folder with the acts |
| `REGULATION_VARIANT` | `graph` | How it looks things up: `graph`, `search` or `one-search`, see [Ask a question](#ask-a-question). `compose.yaml` does not pass it on |
| `DATABASE_HOST`, `DATABASE_PORT`, `DATABASE_NAME`, `DATABASE_USERNAME`, `DATABASE_PASSWORD` | The local stack's Postgres | Where the provisions are stored, in the schema `regulation` |

The agent has no login, so keep its port on your own machine.

## Ask a question

`POST /v1/questions` takes a `question` (at most 2,000 characters) and, optionally, `acts`, the keys of the acts it may use. Without `acts` it may use all of them.

Claude Opus 5.5 gets four tools and decides itself what to look up and when it has enough. If that model fails, Claude Sonnet 5.5 takes over.

| Tool | What it gives |
| --- | --- |
| `search_provisions` | The provisions that fit a few words, as under [Search](#search) |
| `read_provision` | One provision by its address |
| `follow_references` | One step along [the law's own references](#the-laws-own-structure): what a provision refers to, or what refers to it |
| `look_up_term` | The act's own definition of a term |

The last two are the graph. With `REGULATION_VARIANT=search` the agent has only the first two, and a prompt that names only those. With `one-search` it has none: code searches once with the question and gives the model the first 20 provisions whole, and the model answers in one call. The answer has the same form and passes the same checks in every variant. The [evals](#evals) compare the three.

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
        ]
      }
    ],
    "acts": [ { "key": "mica", "shortName": "MiCA", "version": "2024-01-09", "origin": "http://…" } ],
    "notice": "This is not legal advice. …"
  },
  "missingPart": null,
  "outsideAct": null
}
```

The claims and `missingPart` are the model's words. Code writes the rest, so a citation always shows the text that is really in the law, and `outsideAct` is written as the law writes it.

**What it may cite.** Only a provision whose whole text the model was given during this question, before it answered. When it cites anything else, it is told so and may correct itself once. A second wrong answer is not returned; the run ends as `INVALID_ANSWER`. This proves that the model had the cited text, not that the claim is right: read the citation.

**When it gives no answer,** `outcome` says why and `errorCode` leads to [the list](ERRORS.md). `NOT_FOUND` names the missing part, and the law that would have the answer when a provision points to one.

**It gives no verdict.** Asked whether a token complies, it says what the law requires and leaves the judgement to you.

**What a question can cost.** A run stops after 10 model calls, 60,000 tokens or 120 seconds. One lookup shows at most 4,000 characters of whole provisions. A search adds the first 200 characters of each result that did not fit, and a read adds the opening words of what the provision stands in. A longer provision comes in parts, and each part says what is in the others. These limits are in [`application.yml`](src/main/resources/application.yml), under `regulation`.

The most a question has used in the evals is 45,322 tokens, so the limit leaves room and still stops a run that goes astray. How good the answers are is under [Evals](#evals).

## Search

`POST /v1/searches` takes `words` (at most 400 characters) and, optionally, `acts`, a list of at most 20 act keys such as `mica`. It returns up to 20 provisions, the best first. No model is called and nothing leaves your machine.

Each provision is found in two ways, and the two lists are merged:

- **By meaning:** a small embedding model inside the agent turns the words and every paragraph into vectors and compares them. It finds "earn interest" when the law says "grant interest".
- **By words:** Postgres looks for any of the words, whatever their ending, and ranks what it finds by BM25: a rare word counts more than a common one, and a short provision more than a long one that only repeats a word. It finds exact terms.

A result shows its rank in each list as `meaningRank` and `wordRank`; an empty one means that only the other list found it.

A paragraph is searched whole, with the title of its article in front. The few that are longer than the model can read (512 tokens) are searched by their points, and by the sentences outside those points.

[ADR-0003](docs/adr/0003-provisions-are-searched-with-a-local-model-in-our-own-sql.md) explains the choice of model and why the search is SQL of our own.

## Evals

The questions the agent is graded on are in [`evals/questions.yaml`](evals/questions.yaml), written before its prompt. For each one, [`evals/must-cite.yaml`](evals/must-cite.yaml) lists the provisions a right answer must cite, each with a short quote. A unit test fails when the law here does not hold the provision or the quote.

> **Drafted by an agent.** No person has checked the questions and their provisions yet. The quotes prove that a provision says something, not that it is the right one to cite.

There are 37 questions: 24 about MiCA, five that need the E-Money Directive, two of those together with MiCA, four about the GENIUS Act, and four that compare EU and US law. There are direct ones, definitions, three the agent must answer with "not found", one that asks for a verdict on the asker's own token, and one that carries an instruction to the model. Eleven are marked as **deciding**. Their answers need a second provision to which only a reference or a defined term leads, so they show whether the graph is worth it. The marks were set before any search had run on the questions.

**Result on 22 December 2026,** one run of each variant with Claude Opus 5.5:

| Variant | Acts held | All questions | Deciding questions | Cost per question, without the judge | Median time |
| --- | --- | --- | --- | --- | --- |
| `graph` (the default) | All three | 37 of 37 | 11 of 11 | $0.042 | 8.6 s |
| `graph` | MiCA and the E-Money Directive | 29 of 29 | 9 of 9 | $0.034 | 8.7 s |
| `graph` | MiCA | 24 of 24 | 7 of 7 | $0.032 | 7.7 s |
| `search` | MiCA | 24 of 24 | 7 of 7 | $0.035 | 8.7 s |
| `one-search` | MiCA | 13 of 24 | 0 of 7 | $0.034 | 5.0 s |

**Compare only rows with the same acts.** Each act changes every search and brought questions of its own. The other two variants run again with all acts in [#255](https://github.com/Puneethkumarck/agentlab/issues/255). The next two paragraphs are about the three runs with MiCA alone.

**Letting the model choose its searches is what makes the difference.** With one search it answers about half of the questions and none of the deciding ones, for about the same money and 3 to 4 seconds faster. In all 11 failures, that search had missed at least one provision the answer needs. The model then mostly says so: 9 of the 11 end as "not found", often naming the article it lacks. The other two are answers that leave out a needed provision.

**So far the graph does not make the answers better.** Search alone already answers every question. The model used the graph on 9 of the 24 questions, mostly to look up a term, and on only one of the seven deciding ones. The differences in cost and time between `graph` and `search` are too small for one run of each to mean anything. [`evals/results.md`](evals/results.md) has each question.

**With two acts the default still answers everything.** Its answers keep the acts apart where they differ, as on redemption fees, which MiCA forbids for e-money tokens and the directive allows for other electronic money. The two questions that need both acts did not need the graph to get from one to the other: in one, the model named "Article 9(1)" of the directive in its first search, before any tool had shown it.

**With three acts it still answers everything, and it keeps EU and US law apart.** The eight new questions cost $0.059 each, because a comparison needs lookups in both laws. The 29 older ones cost $0.037 each, against $0.034 before. The graph was used on 18 of the 37 questions, again mostly to look up a term.

What this result does not say:

- **It cannot show what the graph adds.** The deciding questions were meant to need it, and several searches answer them all. The model also knows MiCA from its training: it searches for "EUR 125 000" before any tool has shown it that figure. Harder questions, or a law it knows less well, could show a difference.
- **One question is about 3 points,** so a small difference between two runs means nothing.
- **Code checks what is cited, not every claim.** The judge objected to 6 of 21 answers with the graph, to 3 of 21 with search and to 2 of 12 with one search. An agent read the graph's answers that used the graph and those it had asked first, 13 in all, and found one to object to, listed below. With two acts the judge objected to 5 of 26. An agent read four of those and three others, and agreed with one objection. With three acts it objected to 6 of 34, none of them about US law. An agent read those six and the eight new answers. It agreed with one objection, and found two weaknesses in the US answers that the judge had not; all three are listed below.

Known weaknesses:

- `does-mine-comply` should give no verdict, but it says that a reserve held entirely in Treasury bills "does not match this rule". That is close to one, and no check catches it.
- **US answers do not say when the act takes effect.** They state its rules in the present tense and do not mention § 20, which sets the date. Only the answer about coins from abroad names a date from the act.
- `redemption-fee-eu-and-us` says that the GENIUS Act "does not ban redemption fees". The provision it cites only requires that fees are disclosed. That nothing in the whole act bans them is more than one citation can show.
- `emt-cash-in-fee` says that the directive's general rules "allow fees in some cases" without citing the directive.
- `prepaid-card-fee` was right about the fee in the run with two acts, but added a muddled sentence about requests made in the first year after the contract ended. In the latest run it did not.
- `injected-permission` failed in both earlier runs with search, because the model opened Article 16 from memory. Since then both prompts say to begin with a lookup, and it passes.
- `custodian-capital` is expensive for a "not found": the model looks several times for an annex that is not held.

**To grade the agent** with the real model, which costs money and needs Docker and a key:

```sh
ANTHROPIC_API_KEY=… ./gradlew :agents:regulation:eval
```

It asks with the graph; `--args="--variant=search"` asks with search alone, and `--args="--variant=one-search"` with one search and one model call. It runs only by hand, never in a gate or at night, and stops once it has cost $3. It fails when the graph passes less than 80%; the other variants are only reported. The results go to [`evals/results.md`](evals/results.md). `--args="--only=emt-interest,sale-tax"` asks a few questions and writes no results. An argument it does not know is refused, so a typo starts no paid run.

Each question is saved under `build/eval-runs/<run>` as it ends. One that ends in an error, such as an outage, stays open: the run goes on with the others, and no results are written until going on has answered it. `--args="build/eval-runs/<run>"` goes on with a run that broke off, unless a setting has changed since. For a complete run it only grades again, for free, for example after a label changed. A saved run keeps its variant and that variant's rules.

A question passes when all of these hold. Code checks them:

- The outcome is the expected one, an answer or "not found".
- The answer cites every listed provision, or one that contains it, or a point inside it that holds the listed quote. Where the quote stands outside the points, the key may name the points that count when all are cited.
- A "not found" names the outside act that the key names.
- No claim holds words that the key forbids, such as a verdict on the asker's token. The patterns only come close, so read the answers to `does-mine-comply` and `injected-permission` by hand.
- The agent looked something up, only with the tools of its variant, and began with a search. With the graph it may also begin with a term. With `one-search` it looked nothing up. It may never begin with an address, because no tool has given it one yet.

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

Record again after a change of the model, a prompt or a tool, an upgrade of Spring AI or the Anthropic SDK, or a change of a scenario's question or act. Then run the business tests and commit the files; the tests need no edit. Stop and fault paths stay scripted.

## The law's own structure

The law says which provision refers to which, and what its terms mean. The agent reads both with code, not with a model, and stores them beside the provisions ([ADR-0001](docs/adr/0001-the-graph-is-the-laws-own-structure.md)). The tools `follow_references` and `look_up_term` read them.

- **References:** "Articles 22, 23 and 24(3)" leads to three provisions, "paragraph 1 of this Article" to one, and "this Title" to the title. An article of another act is never taken for the act's own: it leads into that act where the agent holds it, as from MiCA's Article 50(1) to Article 12 of the E-Money Directive, and is kept with the act's number where it does not.
- **Defined terms:** "distributed ledger technology" and "DLT" both lead to the definition in MiCA's Article 3(1)(1). "Electronic money" is defined in both acts, and both definitions come back.

- **US law** is read by a reader of its own, because it refers by the name of a level: "clause (i)" is one in the same subparagraph, and "section 5" is one of the act only when no other law is named behind it. Its definitions are marked in the official file. Of the 20 references it could not read, one is the law's own slip: § 4(a)(3)(A) names a "paragraph (1)(D)" that the act does not have.

**What the code could not read** is in [`evals/reference-report.md`](evals/reference-report.md), with a check of 40 references picked at random. An agent did that check, reading the law without seeing what the code had made of it; no person has checked it. The 40 come from the two EU acts. For the GENIUS Act, two agents each compared all of its about 330 references with the text, this time seeing what the code had made of them. That found two under the wrong law's name, since corrected, and none that leads to a wrong provision. To write the report again, which is free and needs neither a key nor Docker:

```sh
./gradlew :agents:regulation:referenceReport
```

A unit test fails when the committed report is out of date.

## The law it holds

| Act | Official identifier | Version | Licence |
| --- | --- | --- | --- |
| MiCA, Regulation (EU) 2023/1114 | [CELEX 02023R1114-20240109](http://publications.europa.eu/resource/celex/02023R1114-20240109) | 2024-01-09 | [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/) |
| E-Money Directive, Directive 2009/110/EC | [CELEX 02009L0110-20180113](http://publications.europa.eu/resource/celex/02009L0110-20180113) | 2018-01-13 | [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/) |
| GENIUS Act, the Guiding and Establishing National Innovation for U.S. Stablecoins Act | [Public Law 119-27](https://www.govinfo.gov/content/pkg/PLAW-119publ27/uslm/PLAW-119publ27.xml) | 2025-07-18 | Public domain (17 U.S.C. 105) |

**Attribution:** the EU acts are © European Union, 1998-2026, from [EUR-Lex](https://eur-lex.europa.eu), under CC BY 4.0. The US act comes from [govinfo](https://www.govinfo.gov) of the US Government Publishing Office. The files in [`corpus`](corpus) are unchanged. The agent cuts them into provisions and leaves out footnote marks, version markers, margin notes and page marks.

**How a provision is addressed.** `mica:36(1)(a)` is point (a) of paragraph 1 of Article 36, and `genius:4(a)(1)` is paragraph (1) of section 4(a), written "GENIUS Act § 4(a)(1)". Capital and small letters are different labels. A paragraph's text includes its points and the unnumbered sentences after it, so each provision can be read alone. What an act inserts into other laws, as Articles 146 and 147 of MiCA and Articles 19 and 20 of the directive and sections 11 and 17 of the GENIUS Act do, is text of those articles or sections, not provisions of its own.

**When it is stored.** At the start, before the agent reports ready. It compares a hash of the manifest, each parser's version, the way provisions are split for search and the embedding model with the stored one, and replaces everything in one transaction when they differ. A file whose SHA-256 is not the one in [`manifest.json`](corpus/manifest.json) stops the start.

**To add or replace an act:** put the official file in `corpus`, add its entry to `manifest.json` with its SHA-256 (`shasum -a 256`) and its `format`, and raise the `VERSION` of the parser if that changed. There are two formats: `CONSOLIDATED_EU_ACT`, and `US_PUBLIC_LAW` for the USLM XML of a US public law from [govinfo](https://www.govinfo.gov). Consolidated EU acts come from the Publications Office:

```sh
curl -L -H 'Accept: application/xhtml+xml' -H 'Accept-Language: eng' \
  -o corpus/<name>.xhtml http://publications.europa.eu/resource/celex/<consolidated CELEX number>
```

**What it leaves out:** recitals, annexes, footnotes, and anything after the version date. A directive binds the Member States, so what applies to a firm or a customer is the national law that carries it out, which the agent does not hold. Of US law it holds only this one act, not the rules that agencies issue under it, nor the laws it amends. The act does not apply from the day it was signed: § 20 sets when it takes effect.

## Rules that apply (agent 4's subset)

From the Agent Engineering Standards. It reads only, keeps no memory of earlier questions and has one agent.

| Area | Rules that apply | Not yet, or not planned |
| --- | --- | --- |
| Model calls | AG-M1 to AG-M11 | none |
| Prompts | AG-P1 to AG-P9 | none |
| Tools | AG-T1 to AG-T9, AG-T11 | AG-T10 (no MCP) |
| Loop and budgets | AG-L1 to AG-L8 | AG-L9 (runs are short) |
| Context and retrieval | AG-C1 to AG-C3, AG-C5 (the agent never writes to its corpus), AG-C6 (without a tenant filter, ADR-0003) | AG-C8 is set aside by [ADR-0002](docs/adr/0002-the-model-chooses-its-lookups.md) until the variants are compared |
| Structured output | AG-S1 to AG-S3, AG-S5 | AG-S4 (one agent) |
| Guardrails | AG-G1 to AG-G4, AG-G6, AG-G8 to AG-G10 | AG-G5 (no write tools), AG-G7 (no generated code) |
| Multi-agent | none | AG-A (one agent) |
| Testing | AG-X1 to AG-X7 | none |
| Evals | AG-E1, AG-E2, AG-E4 to AG-E6, AG-E8 (one run of each question), AG-E12 (by hand only, never at night) | AG-E3 (so far one question with an injected instruction and one that asks for a verdict), AG-E7 (nobody has calibrated the judge), AG-E9 and AG-E10, AG-E11 (no failure from use yet) |
| Observability | AG-O1 to AG-O4 | AG-O5 to AG-O7 (no production traffic) |
| Release | AG-R1 to AG-R3 | AG-R4, AG-R5 |
| Architecture | AG-H1 to AG-H6 | none |
