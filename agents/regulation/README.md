# Regulation assistant (agent 4)

The regulation assistant will answer questions about stablecoin law and cite the exact provisions its answer rests on. It is being built: today it holds the law and lists what it holds. It does not answer questions yet.

It holds one act so far, **MiCA**, the EU regulation on markets in crypto-assets, cut into 1,838 provisions: every article, numbered paragraph and point, each with its own address.

> **Not legal advice.** The EU texts here are consolidated versions. They are documentation and have no legal effect; only the acts published in the Official Journal of the European Union are authentic.

Its [words](CONTEXT.md), [error codes](ERRORS.md) and [decisions](docs/adr) have their own pages.

## Start it

From the repository root. It needs no API key yet.

```sh
docker compose up --build -d --wait regulation
curl -s localhost:8083/v1/acts
```

The answer lists each act with its version date, its origin and its number of provisions.

Outside Docker, it needs Postgres (`docker compose up -d --wait postgres`) and then `./gradlew :agents:regulation:bootRun`.

| Setting | Default | Purpose |
| --- | --- | --- |
| `REGULATION_CORPUS_DIR` | `corpus` | The folder with the acts |
| `DATABASE_HOST`, `DATABASE_PORT`, `DATABASE_NAME`, `DATABASE_USERNAME`, `DATABASE_PASSWORD` | The local stack's Postgres | Where the provisions are stored, in the schema `regulation` |

The agent has no login, so keep its port on your own machine.

## The law it holds

| Act | Official identifier | Version | Licence |
| --- | --- | --- | --- |
| MiCA, Regulation (EU) 2023/1114 | [CELEX 02023R1114-20240109](http://publications.europa.eu/resource/celex/02023R1114-20240109) | 2024-01-09 | [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/) |

**Attribution:** © European Union, 1998-2026, from [EUR-Lex](https://eur-lex.europa.eu), under CC BY 4.0. The file in [`corpus`](corpus) is unchanged. The agent cuts it into provisions and leaves out footnote marks and version markers.

**How a provision is addressed.** `mica:36(1)(a)` is point (a) of paragraph 1 of Article 36. A paragraph's text includes its points and the unnumbered sentences after it, so each provision can be read alone. What MiCA inserts into other laws (Articles 146 and 147) is text of those articles, not provisions of its own.

**When it is stored.** At the start, before the agent reports ready. It compares a hash of the manifest and the parser's version with the stored one, and replaces everything in one transaction when they differ. A file whose SHA-256 is not the one in [`manifest.json`](corpus/manifest.json) stops the start.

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
| Context and retrieval | AG-C5 (the agent never writes to its corpus) | AG-C1 to AG-C3, AG-C6 |
| Guardrails | AG-G8 (no test reads a real key) | AG-G1 to AG-G4, AG-G6, AG-G9, AG-G10 |
| Testing | AG-X1, AG-X7 | AG-X2 to AG-X6 |
| Models, prompts, tools, loop, output, evals, observability, release | none | AG-M, AG-P, AG-T, AG-L, AG-S, AG-E, AG-O, AG-R |
| Not planned | AG-A (one agent), AG-G5 (no write tools), AG-G7 (no generated code), AG-T10 (no MCP) | |
