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

## Not measured

The 38 questions that name a jurisdiction get the new prompt too and are not asked again. The README says so.
