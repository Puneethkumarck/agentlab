## Context

ADR-0003 has one SQL statement rank by meaning and by words and merge both. The word half uses `ts_rank_cd` without a correction for length. Postgres has no ranking of its own that knows how rare a word is, and the image (`pgvector/pgvector:pg18`) has no extension for it.

## What was measured

Each way was put into the statement and `retrievalReport` was run: 21 questions, 38 provisions to find, 16 of them in the 7 deciding questions. Search by meaning alone is the same in every row: 17 among the first 5, 21 among the first 20; deciding 4 and 8.

Lists of 20, equal weight, as in ADR-0003:

| Word ranking | Merged, 5 | Merged, 20 | Words, 5 | Words, 20 | Deciding, merged 5 / 20 |
| --- | --- | --- | --- | --- | --- |
| `ts_rank_cd` (now) | 9 | 19 | 1 | 5 | 2 / 6 |
| `ts_rank_cd`, 1 (divided by the log of the length) | 8 | 19 | 1 | 5 | 1 / 6 |
| `ts_rank_cd`, 2 (divided by the length) | 13 | 19 | 3 | 9 | 3 / 6 |
| `ts_rank`, 2 | 15 | 21 | 4 | 7 | 4 / 8 |
| `ts_rank`, 1 | 15 | 19 | 8 | 14 | 4 / 6 |
| **BM25 (k1 = 1.2, b = 0.75)** | **14** | **19** | **10** | **13** | **4 / 6** |
| BM25 without weight for rare words | 13 | 19 | 9 | 12 | 3 / 6 |
| BM25 without correction for length | 12 | 19 | 9 | 12 | 4 / 6 |
| BM25 with repetitions counted in full | 13 | 19 | 5 | 12 | 3 / 6 |
| Only the damping of repetitions | 12 | 19 | 8 | 11 | 4 / 6 |
| Plain count of the words | 9 | 19 | 1 | 5 | 2 / 6 |

Longer lists before the merge (merged 5 / merged 20):

| Word ranking | 20 | 50 | 100 | all |
| --- | --- | --- | --- | --- |
| BM25 | 14 / 19 | 15 / 21 | 15 / 20 | 15 / 18 |
| `ts_rank`, 1 | 15 / 19 | 16 / 24 | 16 / 22 | 14 / 21 |
| `ts_rank`, 2 | 15 / 21 | 13 / 24 | 12 / 20 | 10 / 21 |

BM25 with a smaller weight for words in the merge (merged 5 / merged 20):

| Weight | Lists of 20 | Lists of 100 |
| --- | --- | --- |
| 0.5 | 16 / 21 | 14 / 24 |
| 0.25 | 16 / 21 | 15 / 22 |

## Decisions

- **BM25 with its textbook parameters.** The merged numbers cannot choose between it and `ts_rank` with a correction for length: they differ by one or two provisions on 21 questions. The reason is that BM25 takes its weights from the corpus. "Token" is in most of MiCA and says little there; in another act it may be rare. The weights follow when #251 and #252 add acts, without a setting to tune. `ts_rank` has no such weight.
- **What helped.** Mostly counting repetitions less and less. A plain count finds 1 provision by words among the first 5, damping alone finds 8, and all of BM25 finds 10. Without the correction for length, or without the weight for rare words, it finds 9. In the merged list the two are worth 2 and 1.
- **The counts come from the searched acts.** They are taken from the same filtered rows as the ranking, so a search in one act is not changed by another act.
- **The merge stays as ADR-0003 has it.** Longer lists go up and down without a trend. A weight of 0.5 with lists of 20 does find more, 16 and 21 against 14 and 19. But a provision found only by words then comes after all 20 found by meaning (0.5 / 61 is less than 1 / 80), so a search that returns 20 never shows it. The 21 is then meaning alone in another order, and the words could no longer add what the meaning misses.
- **The lexemes are read from the stored `tsvector`.** Its positions give the counts, so no new column and no migration. A word counts at most 255 times, which no searched text reaches.

## Where it falls short

The merged list finds 14 among the first 5 and 19 among the first 20; meaning alone finds 17 and 21. None of the ways tried reaches 17. Some reach 21 or more: `ts_rank` with 2, longer lists, and a smaller weight. They are not chosen, for the reasons above. Why the merged list falls short:

- Merging two lists of equal weight gives half of the places to each. Where the words mislead, they push out what the meaning found.
- The questions are in plain words ("earn", "coin") that the law does not use ("grant", "token"), which suits the search by meaning.

The word search stays: it is how an exact term, such as "DLT", is found, and these questions hardly test that. A better order of the merged list is the reranker's task (#253), which is measured against this report.

## Risks

- [Every search reads the words of all searched provisions] → About 30 ms for MiCA instead of 14, measured on this machine. It grows with the corpus; three acts stay far below a second.
- [21 questions are few] → No parameter was tuned on them.
