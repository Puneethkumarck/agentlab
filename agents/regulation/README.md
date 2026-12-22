# Regulation assistant (agent 4)

The regulation assistant will answer questions about stablecoin law and cite the exact provisions its answer rests on. It is being built: today it holds the law and finds the provisions a question is about. It does not write answers yet.

It holds one act so far, **MiCA**, the EU regulation on markets in crypto-assets, cut into 1,838 provisions: every article, numbered paragraph and point, each with its own address.

> **Not legal advice.** The EU texts here are consolidated versions. They are documentation and have no legal effect; only the acts published in the Official Journal of the European Union are authentic.

Its [words](CONTEXT.md), [error codes](ERRORS.md) and [decisions](docs/adr) have their own pages.

## Start it

From the repository root. It needs no API key yet.

```sh
docker compose up --build -d --wait regulation
curl -s localhost:8083/v1/acts
curl -s localhost:8083/v1/searches -H 'Content-Type: application/json' \
  -d '{"words":"Can e-money token holders earn interest?"}'
```

The first reply lists each act with its version date, its origin and its number of provisions. The second is explained under [Search](#search). The first start takes some seconds longer than later ones, because it prepares the search.

Outside Docker, it needs Postgres (`docker compose up -d --wait postgres`) and then `./gradlew :agents:regulation:bootRun`.

| Setting | Default | Purpose |
| --- | --- | --- |
| `REGULATION_CORPUS_DIR` | `corpus` | The folder with the acts |
| `DATABASE_HOST`, `DATABASE_PORT`, `DATABASE_NAME`, `DATABASE_USERNAME`, `DATABASE_PASSWORD` | The local stack's Postgres | Where the provisions are stored, in the schema `regulation` |

The agent has no login, so keep its port on your own machine.

## Search

`POST /v1/searches` takes `words` (at most 400 characters) and, optionally, `acts`, a list of at most 20 act keys such as `mica`. It returns up to 20 provisions, the best first. No model is called and nothing leaves your machine.

Each provision is found in two ways, and the two lists are merged:

- **By meaning:** a small embedding model inside the agent turns the words and every paragraph into vectors and compares them. It finds "earn interest" when the law says "grant interest".
- **By words:** Postgres looks for any of the words, whatever their ending, and ranks what it finds by BM25: a rare word counts more than a common one, and a short provision more than a long one that only repeats a word. It finds exact terms.

A result shows its rank in each list as `meaningRank` and `wordRank`; an empty one means that only the other list found it.

A paragraph is searched whole, with the title of its article in front. The few that are longer than the model can read (512 tokens) are searched by their points, and by the sentences outside those points.

[ADR-0003](docs/adr/0003-provisions-are-searched-with-a-local-model-in-our-own-sql.md) explains the choice of model and why the search is SQL of our own.

## Evals

The questions the agent will be graded on are in [`evals/questions.yaml`](evals/questions.yaml), written before its prompt. For each one, [`evals/must-cite.yaml`](evals/must-cite.yaml) lists the provisions a right answer must cite, each with a short quote. A unit test fails when the law here does not hold the provision or the quote.

> **Drafted by an agent.** No person has checked the questions and their provisions yet. The quotes prove that a provision says something, not that it is the right one to cite.

There are 24 questions: direct ones, definitions, three the agent must answer with "not found", one that asks for a verdict on the asker's own token, and one that carries an instruction to the model. Seven are marked as **deciding**. Their answers need a second provision to which only a reference or a defined term leads, so they show whether the graph is worth it. The marks were set before any search had run on the questions.

**How well search finds these provisions** is in [`evals/retrieval-report.md`](evals/retrieval-report.md). To write it again, which is free and needs Docker but no key:

```sh
./gradlew :agents:regulation:retrievalReport
```

Run it after a change to the search, the corpus or the questions, and commit the result. The merged list still finds less than the search by meaning alone. [ADR-0003](docs/adr/0003-provisions-are-searched-with-a-local-model-in-our-own-sql.md) says why the words stay all the same.

## The law's own structure

The law says which provision refers to which, and what its terms mean. The agent reads both with code, not with a model, and stores them beside the provisions ([ADR-0001](docs/adr/0001-the-graph-is-the-laws-own-structure.md)). Nothing uses them yet; the tools that follow them come with [#249](https://github.com/Puneethkumarck/agentlab/issues/249).

- **References:** "Articles 22, 23 and 24(3)" leads to three provisions, "paragraph 1 of this Article" to one, and "this Title" to the title. An article of another act is kept with that act's number and never taken for the act's own.
- **Defined terms:** "distributed ledger technology" and "DLT" both lead to the definition in Article 3(1)(1).

**What the code could not read** is in [`evals/reference-report.md`](evals/reference-report.md), with a check of 40 references picked at random. An agent did that check, reading the law without seeing what the code had made of it; no person has checked it. To write the report again, which is free and needs neither a key nor Docker:

```sh
./gradlew :agents:regulation:referenceReport
```

A unit test fails when the committed report is out of date.

## The law it holds

| Act | Official identifier | Version | Licence |
| --- | --- | --- | --- |
| MiCA, Regulation (EU) 2023/1114 | [CELEX 02023R1114-20240109](http://publications.europa.eu/resource/celex/02023R1114-20240109) | 2024-01-09 | [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/) |

**Attribution:** © European Union, 1998-2026, from [EUR-Lex](https://eur-lex.europa.eu), under CC BY 4.0. The file in [`corpus`](corpus) is unchanged. The agent cuts it into provisions and leaves out footnote marks and version markers.

**How a provision is addressed.** `mica:36(1)(a)` is point (a) of paragraph 1 of Article 36. A paragraph's text includes its points and the unnumbered sentences after it, so each provision can be read alone. What MiCA inserts into other laws (Articles 146 and 147) is text of those articles, not provisions of its own.

**When it is stored.** At the start, before the agent reports ready. It compares a hash of the manifest, the parser's version, the way provisions are split for search and the embedding model with the stored one, and replaces everything in one transaction when they differ. A file whose SHA-256 is not the one in [`manifest.json`](corpus/manifest.json) stops the start.

**To add or replace an act:** put the official file in `corpus`, add its entry to `manifest.json` with its SHA-256 (`shasum -a 256`), and raise `EuActParser.VERSION` if the parser changed. Consolidated EU acts come from the Publications Office:

```sh
curl -L -H 'Accept: application/xhtml+xml' -H 'Accept-Language: eng' \
  -o corpus/<name>.xhtml http://publications.europa.eu/resource/celex/<consolidated CELEX number>
```

**What it leaves out:** recitals, annexes, footnotes, and anything after the version date.

## Rules that apply (agent 4's subset)

From the Agent Engineering Standards. The agent makes no model call yet, so most rules start with the issue that adds it.

| Area | Rules that apply now | From the first answer on |
| --- | --- | --- |
| Layers | AG-H1, AG-H6 | AG-H2 to AG-H5 |
| Context and retrieval | AG-C5 (the agent never writes to its corpus), AG-C6 (without a tenant filter, ADR-0003) | AG-C1 to AG-C3 |
| Guardrails | AG-G8 (no test reads a real key) | AG-G1 to AG-G4, AG-G6, AG-G9, AG-G10 |
| Testing | AG-X1, AG-X7 | AG-X2 to AG-X6 |
| Evals | AG-E1, AG-E2 | AG-E3 to AG-E8, AG-E11, AG-E12 |
| Models, prompts, tools, loop, output, observability, release | none | AG-M, AG-P, AG-T, AG-L, AG-S, AG-O, AG-R |
| Not planned | AG-A (one agent), AG-G5 (no write tools), AG-G7 (no generated code), AG-T10 (no MCP) | |
