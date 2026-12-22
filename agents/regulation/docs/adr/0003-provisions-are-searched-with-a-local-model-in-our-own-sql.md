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
- **`ts_rank` divided by the length.** One function call, and slightly better in the merged list on our questions: 15 against 14 among the first 5, and 21 against 19 among the first 20. Rejected all the same: it has no weight for rare words, finds fewer than half as many by words alone among the first 5 (4 against 10), and a lead of one or two provisions on 21 questions is too small to choose by.
- **Half the weight for words in the merge.** Finds more on our questions: 16 and 21. Rejected, because a provision found only by its words would then come after all 20 found by meaning, so a search that returns 20 would never show it. Finding what the meaning misses is what the words are for.
- **Longer lists before the merge.** 15 and 21 with lists of 50, 15 and 18 without a limit: up and down, without a trend. Left at 20.

## Consequences

- Another model or another way to split provisions means embedding the corpus again. The corpus hash covers both, so this happens at the next start.
- The agent's image grows by about 140 MB for the model and its native libraries.
- The merged list finds less than the search by meaning alone: 14 against 17 of 38 among the first 5, and 19 against 21 among the first 20. No way tried reached 17; some reached 21, and we gave that up for the reasons above. A better order is the reranker's task.
- A search reads the words of every provision it searches, which takes about 30 ms for MiCA. It grows with the corpus.
