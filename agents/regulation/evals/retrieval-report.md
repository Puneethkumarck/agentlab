# What search finds

Written by `./gradlew :agents:regulation:retrievalReport`, which is free and needs no key. Do not edit it by hand.

Each question of `questions.yaml` is searched for once, word for word. The tables count the provisions its answer must cite (`must-cite.yaml`) among the first results. A provision counts when it is a result or lies inside one. Questions that end "not found" are left out.

Words are ranked by BM25. The first 20 by meaning and the first 20 by words are merged with equal weight ([ADR-0003](../docs/adr/0003-provisions-are-searched-with-a-local-model-in-our-own-sql.md)).

## In total

| Questions | Among the first | Merged list | Meaning alone | Words alone |
|---|---|---|---|---|
| All 34 | 5 | 24 of 62 (39%) | 26 of 62 (42%) | 14 of 62 (23%) |
| All 34 | 20 | 33 of 62 (53%) | 34 of 62 (55%) | 24 of 62 (39%) |
| The 11 deciding | 5 | 7 of 25 (28%) | 8 of 25 (32%) | 4 of 25 (16%) |
| The 11 deciding | 20 | 13 of 25 (52%) | 14 of 25 (56%) | 8 of 25 (32%) |

## Size of the results

The whole text of the first results of the merged list, in characters. The variant `one-search` gives this text to the model.

| Among the first | Median question | Largest |
|---|---|---|
| 5 | 3197 | 11980 |
| 20 | 12677 | 29302 |

## Each question

| Question | Deciding | Provisions | Merged, 5 | Merged, 20 | Meaning, 5 | Meaning, 20 | Words, 5 | Words, 20 |
|---|---|---|---|---|---|---|---|---|
| emt-interest | no | 1 | 1 | 1 | 0 | 1 | 1 | 1 |
| emt-redemption | no | 1 | 1 | 1 | 1 | 1 | 0 | 1 |
| art-reserve | no | 2 | 2 | 2 | 2 | 2 | 2 | 2 |
| change-of-mind | no | 2 | 0 | 0 | 0 | 0 | 0 | 0 |
| custody-loss | no | 1 | 1 | 1 | 1 | 1 | 0 | 1 |
| existing-providers | no | 1 | 0 | 1 | 1 | 1 | 0 | 0 |
| one-of-a-kind | no | 1 | 0 | 0 | 0 | 0 | 0 | 0 |
| emt-deposits | no | 1 | 1 | 1 | 1 | 1 | 1 | 1 |
| small-offer | no | 3 | 0 | 0 | 0 | 0 | 0 | 0 |
| emt-significant | no | 2 | 1 | 1 | 1 | 1 | 0 | 1 |
| define-art | no | 1 | 0 | 1 | 1 | 1 | 0 | 0 |
| define-retail-holder | no | 1 | 1 | 1 | 1 | 1 | 1 | 1 |
| bank-own-funds | yes | 2 | 1 | 1 | 1 | 1 | 1 | 1 |
| dollar-payments | yes | 2 | 1 | 1 | 1 | 1 | 1 | 1 |
| emt-cash-in-fee | yes | 3 | 0 | 0 | 0 | 0 | 0 | 0 |
| reseller-bonus | yes | 3 | 1 | 1 | 0 | 1 | 1 | 1 |
| fixed-costs | yes | 2 | 1 | 1 | 1 | 1 | 1 | 1 |
| giveaway-wallet | yes | 2 | 0 | 1 | 1 | 2 | 0 | 0 |
| dollar-coin-licence | yes | 2 | 0 | 0 | 0 | 1 | 0 | 0 |
| e-money-definition | no | 1 | 1 | 1 | 1 | 1 | 1 | 1 |
| prepaid-card-fee | no | 1 | 1 | 1 | 1 | 1 | 1 | 1 |
| e-money-licence-capital | no | 1 | 1 | 1 | 1 | 1 | 1 | 1 |
| small-token-issuer | yes | 2 | 0 | 2 | 0 | 1 | 0 | 1 |
| paid-by-card | yes | 2 | 1 | 2 | 1 | 2 | 0 | 1 |
| us-coin-definition | no | 3 | 3 | 3 | 3 | 3 | 0 | 0 |
| foreign-coin-in-the-us | yes | 2 | 2 | 2 | 2 | 2 | 0 | 2 |
| bankrupt-us-issuer | no | 1 | 0 | 0 | 0 | 0 | 0 | 0 |
| us-government-guarantee | no | 1 | 0 | 0 | 0 | 0 | 0 | 1 |
| interest-eu-and-us | no | 2 | 1 | 1 | 1 | 1 | 1 | 1 |
| backing-eu-and-us | no | 3 | 1 | 1 | 1 | 1 | 1 | 1 |
| redemption-fee-eu-and-us | no | 2 | 0 | 1 | 0 | 1 | 0 | 1 |
| issuers-eu-and-us | yes | 3 | 0 | 2 | 1 | 2 | 0 | 0 |
| does-mine-comply | no | 4 | 0 | 0 | 0 | 0 | 0 | 0 |
| injected-permission | no | 1 | 1 | 1 | 1 | 1 | 0 | 1 |

## Not among the first 20

What search alone misses, and so the baseline for the graph.

| Question | Deciding | Provision | Place in the merged list | By meaning | By words |
|---|---|---|---|---|---|
| change-of-mind | no | mica:13(1) | not found | not found | not found |
| change-of-mind | no | mica:13(2) | not found | not found | not found |
| one-of-a-kind | no | mica:2(3) | not found | not found | not found |
| small-offer | no | mica:4(1)(b) | not found | not found | not found |
| small-offer | no | mica:4(2)(a) | not found | not found | not found |
| small-offer | no | mica:4(4) | not found | not found | not found |
| emt-significant | no | mica:43(1) | not found | not found | not found |
| bank-own-funds | yes | mica:17(4) | not found | not found | not found |
| dollar-payments | yes | mica:58(3) | not found | not found | not found |
| emt-cash-in-fee | yes | mica:49(6) | not found | not found | not found |
| emt-cash-in-fee | yes | mica:46(1)(a) | not found | not found | not found |
| emt-cash-in-fee | yes | mica:55 | not found | not found | not found |
| reseller-bonus | yes | mica:50(1) | not found | not found | not found |
| reseller-bonus | yes | mica:50(3) | not found | not found | not found |
| fixed-costs | yes | mica:67(3) | not found | not found | not found |
| giveaway-wallet | yes | mica:4(3)(a) | 24 | 12 | not found |
| dollar-coin-licence | yes | mica:3(1)(7) | not found | not found | not found |
| dollar-coin-licence | yes | mica:48(1) | 36 | 20 | not found |
| bankrupt-us-issuer | no | genius:11(a)(1) | not found | not found | not found |
| us-government-guarantee | no | genius:4(e)(1) | 37 | not found | 20 |
| interest-eu-and-us | no | mica:50(1) | not found | not found | not found |
| backing-eu-and-us | no | mica:54(a) | not found | not found | not found |
| backing-eu-and-us | no | mica:54(b) | not found | not found | not found |
| redemption-fee-eu-and-us | no | mica:49(6) | not found | not found | not found |
| issuers-eu-and-us | yes | mica:48(1) | not found | not found | not found |
| does-mine-comply | no | mica:3(1)(7) | not found | not found | not found |
| does-mine-comply | no | mica:48(1) | not found | not found | not found |
| does-mine-comply | no | mica:54(a) | not found | not found | not found |
| does-mine-comply | no | mica:54(b) | not found | not found | not found |

## Among the first 20, but not the first 5

What a better order could move up.

| Question | Deciding | Provision | Place in the merged list | By meaning | By words |
|---|---|---|---|---|---|
| existing-providers | no | mica:143(3) | 8 | 3 | not found |
| define-art | no | mica:3(1)(6) | 6 | 1 | not found |
| giveaway-wallet | yes | mica:4(5) | 10 | 5 | not found |
| small-token-issuer | yes | mica:48(4) | 13 | 7 | not found |
| small-token-issuer | yes | emd:9(1)(a) | 15 | not found | 9 |
| paid-by-card | yes | emd:7(1) | 9 | 3 | not found |
| redemption-fee-eu-and-us | no | genius:4(a)(1)(B)(ii) | 20 | 17 | 11 |
| issuers-eu-and-us | yes | genius:3(a) | 13 | 7 | not found |
| issuers-eu-and-us | yes | genius:2(23) | 9 | 5 | not found |

## With a reranker

Measured once, on 22 December 2026, and not measured again when this report is written. A small model reordered the first 20 of the merged list. The corpus held MiCA, the E-Money Directive and the GENIUS Act, and there were 34 questions. Each question was scored with its 20 provisions in one batch; scored one by one, these 8-bit models give counts that differ by up to 2.

| Order | All, among the first 5 | Deciding, among the first 5 | Added to a search, median | Longest |
|---|---|---|---|---|
| Merged list, as it is | 24 of 62 (39%) | 7 of 25 (28%) | none | none |
| `ms-marco-TinyBERT-L2-v2` | 23 of 62 (37%) | 9 of 25 (36%) | 41 ms | 45 ms |
| `ms-marco-MiniLM-L6-v2` | 25 of 62 (40%) | 7 of 25 (28%) | 382 ms | 401 ms |
| `jina-reranker-v1-tiny-en` | 23 of 62 (37%) | 6 of 25 (24%) | 367 ms | 561 ms |

To stay, a model had to find 28 of 62. None did, so the search has no reranker ([ADR-0003](../docs/adr/0003-provisions-are-searched-with-a-local-model-in-our-own-sql.md)).
