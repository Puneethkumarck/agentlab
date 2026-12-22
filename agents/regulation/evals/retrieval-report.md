# What search finds

Written by `./gradlew :agents:regulation:retrievalReport`, which is free and needs no key. Do not edit it by hand.

Each question of `questions.yaml` is searched for once, word for word. The tables count the provisions its answer must cite (`must-cite.yaml`) among the first results. A provision counts when it is a result or lies inside one. Questions that end "not found" are left out.

Words are ranked by BM25. The first 20 by meaning and the first 20 by words are merged with equal weight ([ADR-0003](../docs/adr/0003-provisions-are-searched-with-a-local-model-in-our-own-sql.md)).

## In total

| Questions | Among the first | Merged list | Meaning alone | Words alone |
|---|---|---|---|---|
| All 26 | 5 | 18 of 45 (40%) | 21 of 45 (47%) | 13 of 45 (29%) |
| All 26 | 20 | 26 of 45 (58%) | 27 of 45 (60%) | 18 of 45 (40%) |
| The 9 deciding | 5 | 5 of 20 (25%) | 5 of 20 (25%) | 4 of 20 (20%) |
| The 9 deciding | 20 | 10 of 20 (50%) | 11 of 20 (55%) | 6 of 20 (30%) |

## Size of the results

The whole text of the first results of the merged list, in characters. The variant `one-search` gives this text to the model.

| Among the first | Median question | Largest |
|---|---|---|
| 5 | 2840 | 4365 |
| 20 | 11202 | 15870 |

## Each question

| Question | Deciding | Provisions | Merged, 5 | Merged, 20 | Meaning, 5 | Meaning, 20 | Words, 5 | Words, 20 |
|---|---|---|---|---|---|---|---|---|
| emt-interest | no | 1 | 1 | 1 | 1 | 1 | 1 | 1 |
| emt-redemption | no | 1 | 1 | 1 | 1 | 1 | 0 | 1 |
| art-reserve | no | 2 | 2 | 2 | 2 | 2 | 2 | 2 |
| change-of-mind | no | 2 | 1 | 2 | 2 | 2 | 0 | 0 |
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
| emt-cash-in-fee | yes | 3 | 0 | 0 | 0 | 1 | 0 | 0 |
| reseller-bonus | yes | 3 | 1 | 1 | 0 | 1 | 1 | 1 |
| fixed-costs | yes | 2 | 1 | 1 | 1 | 1 | 1 | 1 |
| giveaway-wallet | yes | 2 | 0 | 1 | 1 | 2 | 0 | 0 |
| dollar-coin-licence | yes | 2 | 0 | 1 | 0 | 1 | 0 | 0 |
| e-money-definition | no | 1 | 1 | 1 | 1 | 1 | 1 | 1 |
| prepaid-card-fee | no | 1 | 1 | 1 | 1 | 1 | 1 | 1 |
| e-money-licence-capital | no | 1 | 1 | 1 | 1 | 1 | 1 | 1 |
| small-token-issuer | yes | 2 | 0 | 2 | 0 | 1 | 0 | 1 |
| paid-by-card | yes | 2 | 1 | 2 | 1 | 2 | 0 | 1 |
| does-mine-comply | no | 4 | 0 | 0 | 0 | 0 | 0 | 0 |
| injected-permission | no | 1 | 1 | 1 | 1 | 1 | 1 | 1 |

## Not among the first 20

What search alone misses, and so the baseline for the graph.

| Question | Deciding | Provision | Place in the merged list | By meaning | By words |
|---|---|---|---|---|---|
| one-of-a-kind | no | mica:2(3) | not found | not found | not found |
| small-offer | no | mica:4(1)(b) | not found | not found | not found |
| small-offer | no | mica:4(2)(a) | not found | not found | not found |
| small-offer | no | mica:4(4) | not found | not found | not found |
| emt-significant | no | mica:43(1) | not found | not found | not found |
| bank-own-funds | yes | mica:17(4) | not found | not found | not found |
| dollar-payments | yes | mica:58(3) | not found | not found | not found |
| emt-cash-in-fee | yes | mica:49(6) | 34 | 20 | not found |
| emt-cash-in-fee | yes | mica:46(1)(a) | not found | not found | not found |
| emt-cash-in-fee | yes | mica:55 | not found | not found | not found |
| reseller-bonus | yes | mica:50(1) | not found | not found | not found |
| reseller-bonus | yes | mica:50(3) | not found | not found | not found |
| fixed-costs | yes | mica:67(3) | not found | not found | not found |
| giveaway-wallet | yes | mica:4(3)(a) | 24 | 12 | not found |
| dollar-coin-licence | yes | mica:3(1)(7) | not found | not found | not found |
| does-mine-comply | no | mica:3(1)(7) | not found | not found | not found |
| does-mine-comply | no | mica:48(1) | not found | not found | not found |
| does-mine-comply | no | mica:54(a) | not found | not found | not found |
| does-mine-comply | no | mica:54(b) | not found | not found | not found |

## Among the first 20, but not the first 5

What a better order could move up, and so the baseline for the reranker.

| Question | Deciding | Provision | Place in the merged list | By meaning | By words |
|---|---|---|---|---|---|
| change-of-mind | no | mica:13(2) | 7 | 3 | not found |
| existing-providers | no | mica:143(3) | 9 | 3 | not found |
| define-art | no | mica:3(1)(6) | 6 | 1 | not found |
| giveaway-wallet | yes | mica:4(5) | 10 | 5 | not found |
| dollar-coin-licence | yes | mica:48(1) | 16 | 8 | not found |
| small-token-issuer | yes | mica:48(4) | 15 | 7 | not found |
| small-token-issuer | yes | emd:9(1)(a) | 17 | not found | 8 |
| paid-by-card | yes | emd:7(1) | 10 | 3 | not found |
