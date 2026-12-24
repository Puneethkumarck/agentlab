# Design: search one jurisdiction

## Decisions

- **The jurisdiction becomes a list of acts before the query.** The held acts of that jurisdiction, within the question's limit, go into the search as the limit does today. The SQL and `/v1/searches` stay as they are.
- **An empty list never reaches the search,** because there it means every act. A jurisdiction without an act to search is refused first.
- **The two refusals exist already.** Without a limit, an unknown jurisdiction is `AGL-REG-0101`, and the message lists those held. With a limit, one outside it is `AGL-REG-0109`, whether it is held or not: the model must not learn of an act it may not use.
- **A jurisdiction and not an act.** The prompt's rule is about jurisdictions, and one can have several acts: the EU has two. The name is the one in the list of acts, in any case.
- **The prompt asks for the searches, code does not make them.** Code cannot tell that "e-money token" points to the EU. A question that points to one jurisdiction keeps to one search.
- **All in one step,** since a run has 10 steps and each step sends all earlier results again.
- **New versions, `v8` for `graph` and `v9` for `search`.** `v7` of `one-search` has no search to aim.
- **Size of a result: unchanged.** The highest of the 23 questions used 49,220 of 60,000 tokens. The two highest and `giveaway-wallet` are asked first; if one passes the limit, the size of an aimed result is settled before the rest is asked.

## The rule for the result, fixed before any paid run

- **As good as before:** all 23 questions pass in at least two of three results, as they do now. A question that passes less often than before is named, also when it still passes.
- **Worse:** if a question no longer passes, the change is not merged. The owner decides.
- **Better** is read from the acts cited: `giveaway-wallet` by hand, and the other questions without a term of one jurisdiction from the table. No grader checks it, so the README says what was counted.
- **No second try at the prompt within the $5.** The first run's three questions count as part of the first pass.

## The second wording, `v10` for `graph` and `v11` for `search`

The review found three points in `v8` where the prompt works against itself, and the owner approved a second wording and at most $5 more on 2026-12-24.

- **A home or a currency that is only mentioned points to no jurisdiction.** With `v8`, "dollar stablecoins" once led to a search in the US only.
- **A first search that misses is no reason to leave a jurisdiction out.** Its law may use other words, as Japan's does.
- **The search for a jurisdiction that is not held names none.** Naming it is always an error.

`v8` stays, because the first measurement was made with it. `v9` was never asked and is removed.

**The rule for the second result, fixed before its runs.** The change is merged when each of the 23 questions and of the five others passes in at least two of three results, and `giveaway-wallet` and `custody-anywhere` each give the rule of the EU and Japan, and `custody-anywhere` also that of the US, in at least two of three. A question that passes less often than before is named. Otherwise the owner decides. There is no third wording on this money.

**The order of the runs.** First the five questions that are most likely to show a fault: `custodian-capital`, `custody-anywhere`, `giveaway-wallet`, `singapore-licence` and `jp-swiss-exchange`. The runs stop there, and the owner decides, if one uses more than 55,000 tokens, if a search for Singapore is an error, or if `custody-anywhere` is searched in one jurisdiction only. All 28 are asked once before any is asked again. If the money does not last for three results each, the owner decides too.

The five are `singapore-licence` and `sale-tax` (a law that is not held), `jp-swiss-exchange` (a home that is only mentioned), `soliciting-eu-and-japan` and `backing-eu-and-us` (two compared). All five passed three of three before.

## Not measured

The other 33 questions that name a jurisdiction, and the variants `search` and `langgraph`. The README says so.
