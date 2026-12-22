# The graph is the law's own structure, read by code

The owner asked for agentic graph RAG. "Graph RAG" often means that a model reads the corpus, extracts entities and relations, and writes summaries of the clusters it finds. We build the graph another way: code reads it from the official files. Provisions sit inside each other, refer to each other, and define terms, and the law states all three explicitly. MiCA alone names other articles about 900 times. A graph read by code is exact, costs nothing, is the same on every build and can be tested. An extracted one can invent a relation, and in law a wrong relation is a wrong answer.

The graph lives in ordinary tables in the Postgres every agent shares (platform ADR-0001), as provisions, references and defined terms. The agent follows references one step at a time, so no graph query language is needed. Building it counts resolved and unresolved references and reports each one it could not read; none is dropped silently.

## Considered options

- **A graph extracted by a model, with community summaries.** Better at broad questions such as "what are the themes of this act". Not needed for pinpoint questions, and every rebuild costs money. Kept as a backlog issue, to be taken up if the evals show a gap that structure cannot close.
- **Neo4j.** Built for long paths. We follow one step per tool call, over a few thousand provisions, so a second store buys nothing. Rejected.
- **Apache AGE in Postgres.** The same reason, and the pinned pgvector image does not hold it. Rejected.
- **"Uses term" relations from every provision to the terms in it.** Words such as "crypto-asset" are in nearly every article, so these say nothing. Left out; a term leads only to its definition.

## Consequences

- Each publisher's format needs its own parser: one for EU acts, one for US public laws.
- Relations the law does not state, such as "this duty applies to that kind of issuer", are not in the graph. The model works them out from the text.
