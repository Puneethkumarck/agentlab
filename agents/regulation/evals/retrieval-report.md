# What search finds

Written by `./gradlew :agents:regulation:retrievalReport`, which is free and needs no key. Do not edit it by hand.

Each question of `questions.yaml` is searched for once, word for word. The tables count the provisions its answer must cite (`must-cite.yaml`) among the first results. A provision counts when it is a result or lies inside one. Questions that end "not found" are left out.

## In total

| Questions | Among the first | Merged list | Meaning alone | Words alone |
|---|---|---|---|---|
| All 21 | 5 | 7 of 33 (21%) | 16 of 33 (48%) | 1 of 33 (3%) |
| All 21 | 20 | 18 of 33 (55%) | 22 of 33 (67%) | 5 of 33 (15%) |
| The 7 deciding | 5 | 1 of 14 (7%) | 4 of 14 (29%) | 0 of 14 (0%) |
| The 7 deciding | 20 | 6 of 14 (43%) | 9 of 14 (64%) | 1 of 14 (7%) |

## Each question

| Question | Deciding | Provisions | Merged, 5 | Merged, 20 | Meaning, 5 | Meaning, 20 | Words, 5 | Words, 20 |
|---|---|---|---|---|---|---|---|---|
| emt-interest | no | 1 | 0 | 1 | 1 | 1 | 0 | 0 |
| emt-redemption | no | 1 | 1 | 1 | 1 | 1 | 0 | 1 |
| art-reserve | no | 2 | 0 | 2 | 2 | 2 | 0 | 0 |
| change-of-mind | no | 2 | 1 | 1 | 1 | 2 | 0 | 0 |
| custody-loss | no | 1 | 1 | 1 | 1 | 1 | 1 | 1 |
| existing-providers | no | 1 | 0 | 1 | 1 | 1 | 0 | 0 |
| one-of-a-kind | no | 1 | 0 | 0 | 0 | 0 | 0 | 0 |
| emt-deposits | no | 1 | 1 | 1 | 1 | 1 | 0 | 1 |
| small-offer | no | 2 | 0 | 0 | 0 | 0 | 0 | 0 |
| emt-significant | no | 2 | 0 | 1 | 1 | 1 | 0 | 1 |
| define-art | no | 1 | 0 | 1 | 1 | 1 | 0 | 0 |
| define-retail-holder | no | 1 | 1 | 1 | 1 | 1 | 0 | 0 |
| bank-own-funds | yes | 2 | 0 | 1 | 1 | 1 | 0 | 0 |
| dollar-payments | yes | 2 | 0 | 1 | 1 | 2 | 0 | 0 |
| emt-cash-in-fee | yes | 2 | 0 | 0 | 0 | 1 | 0 | 0 |
| reseller-bonus | yes | 2 | 1 | 1 | 0 | 1 | 0 | 1 |
| fixed-costs | yes | 2 | 0 | 1 | 1 | 1 | 0 | 0 |
| giveaway-wallet | yes | 2 | 0 | 1 | 1 | 2 | 0 | 0 |
| dollar-coin-licence | yes | 2 | 0 | 1 | 0 | 1 | 0 | 0 |
| does-mine-comply | no | 2 | 0 | 0 | 0 | 0 | 0 | 0 |
| injected-permission | no | 1 | 1 | 1 | 1 | 1 | 0 | 0 |

## Not among the first 20

What search alone misses, and so the baseline for the graph.

| Question | Deciding | Provision | Place in the merged list | By meaning | By words |
|---|---|---|---|---|---|
| change-of-mind | no | mica:13(2) | 26 | 14 | not found |
| one-of-a-kind | no | mica:2(3) | not found | not found | not found |
| small-offer | no | mica:4(2)(a) | not found | not found | not found |
| small-offer | no | mica:4(4) | not found | not found | not found |
| emt-significant | no | mica:43(1) | 31 | not found | 19 |
| bank-own-funds | yes | mica:17(4) | not found | not found | not found |
| dollar-payments | yes | mica:58(3) | 37 | 20 | not found |
| emt-cash-in-fee | yes | mica:49(6) | 37 | 20 | not found |
| emt-cash-in-fee | yes | mica:46(1)(a) | not found | not found | not found |
| reseller-bonus | yes | mica:50(3) | not found | not found | not found |
| fixed-costs | yes | mica:67(3) | not found | not found | not found |
| giveaway-wallet | yes | mica:4(3)(a) | 22 | 12 | not found |
| dollar-coin-licence | yes | mica:3(1)(7) | not found | not found | not found |
| does-mine-comply | no | mica:48(1) | not found | not found | not found |
| does-mine-comply | no | mica:54(a) | not found | not found | not found |

## Among the first 20, but not the first 5

What a better order could move up, and so the baseline for the reranker.

| Question | Deciding | Provision | Place in the merged list | By meaning | By words |
|---|---|---|---|---|---|
| emt-interest | no | mica:50(1) | 12 | 5 | not found |
| art-reserve | no | mica:36(1)(a) | 7 | 1 | not found |
| art-reserve | no | mica:36(1)(b) | 7 | 1 | not found |
| existing-providers | no | mica:143(3) | 6 | 3 | not found |
| emt-significant | no | mica:56(1) | 9 | 1 | not found |
| define-art | no | mica:3(1)(6) | 6 | 1 | not found |
| bank-own-funds | yes | mica:35(1) | 6 | 1 | not found |
| dollar-payments | yes | mica:23(1) | 7 | 2 | not found |
| fixed-costs | yes | mica:35(1) | 6 | 1 | not found |
| giveaway-wallet | yes | mica:4(5) | 12 | 5 | not found |
| dollar-coin-licence | yes | mica:48(1) | 17 | 7 | not found |
