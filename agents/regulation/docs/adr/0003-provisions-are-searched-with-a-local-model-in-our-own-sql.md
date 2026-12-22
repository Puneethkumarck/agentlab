# Provisions are searched with a local embedding model, in our own SQL

A search compares vectors and words and merges both rankings (AG-C6). Five choices there are not the obvious ones.

- **The embedding model runs inside the agent.** It is `bge-small-en-v1.5`, quantised, from LangChain4j's Maven package. Tests, builds and the running agent need no key, no download and no second service, and the version is pinned like any library. On an M-series Mac all 757 paragraphs of MiCA take about five seconds.
- **LangChain4j's class, not Spring AI's.** Spring AI's `TransformersEmbeddingModel` (2.1.1) averages over all tokens, while LangChain4j's reads this model at its first token, as its authors do. Spring AI's also brings PyTorch along. The class stays behind a domain port, and nothing else of LangChain4j is used.
- **Our own SQL through jOOQ, not Spring AI's `PgVectorStore`.** One statement does the vector ranking, the word ranking and their fusion (k = 60), with the filter on acts inside it.
- **Words are ranked by BM25, written in that statement.** Postgres's own `ts_rank_cd` counted how often any searched word occurs, so long provisions that repeat "token" came first, and it cannot tell a rare word from a common one. BM25 takes both from the corpus itself, so its weights follow when an act is added. Its parameters are the textbook ones (k1 = 1.2, b = 0.75), not tuned on our few questions. Among the first 5, the word search now finds 10 of the 38 provisions the eval's answers must cite, and before 1. The counts come from the acts that are searched.
- **Exact vector search, without an index.** A few thousand rows take milliseconds, and no result is lost to an approximation. The numbers of a quantised model can still differ a little between processors, so tests of the order use vectors set by hand.

A provision is the unit of search, with the title of its article in front. This departs from AG-C8's 200 to 1,000 tokens with overlap: a paragraph of law is short but complete, a citation has to point at exactly one, and what surrounds it is one step away. A paragraph longer than the model reads (512 tokens) is searched by its points. There is no tenant filter (AG-C6), because every act is public and everyone sees the same corpus.

## Considered options

- **A hosted embedding model.** Probably better at ranking. It needs a second provider and key, and no test could run without recordings. The first thing to try if the free retrieval report stays under its bar.
- **`bge-small-en-v1.5` unquantised.** 133 MB, too large for GitHub and not packaged. Rejected.
- **A reranker from the start (AG-C8).** `bge-reranker-base` is 1.1 GB. A small one is about 23 MB and would need a home. It gets its own ticket, measured against the report without it.

- **`ts_rank` divided by the length, or by its log.** One function call, and as good in the merged list on our questions. It has no weight for rare words, so what is common in one act counts as much as what is rare in it. Rejected.
- **A smaller weight for words, or longer lists, in the merge.** Measured with the word ranking (#261): the results go up and down by a few provisions without a trend. Left as it is.

## Consequences

- The merged list still finds less than the search by meaning alone: 14 against 17 of 38 among the first 5, and 19 against 21 among the first 20. No way tried changed that for the first 5. The words stay for exact terms, which these questions hardly test; a better order is the reranker's task.
- A search reads the words of every provision it searches, which takes about 30 ms for MiCA. It grows with the corpus.

- Another model or another way to split provisions means embedding the corpus again. The corpus hash covers both, so this happens at the next start.
- The agent's image grows by about 140 MB for the model and its native libraries.
