# Design

## Context

`reference`, `division`, `division_article` and `defined_term` hold the law's structure. `ModelLookup` decides what the model is shown and records it in `GivenProvisions`, which decides what can be cited. The eval has one variant, fixed in code. In both runs of #247 the variant with search answered all seven deciding questions, so this eval can show a loss or a change in cost, but hardly a gain.

## Decisions

**A port of its own for the graph.** `LawStructure` in the domain gives the references out of and into a provision, and definitions. jOOQ answers it from the stored tables. `GraphLookup` turns that into what the model sees, beside `ModelLookup`. Both show texts by one rule (whole while they fit, then shortened), which moves into a class they share.

**Into a provision includes what names its article.** Article 17(4) of MiCA lifts Article 35 for banks and names only "35". A model that asks about `35(1)` must see it. So the results are ordered: exact, inside, above, then division.

**The words of the reference come with each result.** They tell the model why it is there ("without prejudice to", "Articles 16, 18 … shall not apply") without a second read.

**A term is matched by its form, not its meaning.** Lower case, no quotation marks, and a plural "s" dropped. Meaning is what the search is for.

**The variant picks tools and prompt together.** `regulation.variant` and one system prompt version for each variant. `graph` gets v2: v1 plus the two tools, when to use each, and that a run begins with a search or a term, never with an address from memory. `search` gets v3: v1 plus the same rule, so that the two variants differ only by the graph. The rule was fixed before any run of this variant. The model broke it in both runs of #247, on the question with the injected instruction.

**Limits.** 8 results with text and 4,000 characters, as in the search. 40 more addresses cost about 200 tokens and save a second lookup. Runs keep 10 steps and 60,000 tokens.

**The act of a term.** The issue asks for "in one act or in all", while the spec said no tool takes an act. `look_up_term` may name one act, and code still refuses one outside the question's limit.

**Order of spending.** After the review: the injected question and three deciding ones with `graph`, read by hand; the rest in the same folder; then all 24 with `search`, so that both rows come from the same day and settings. The prompt may be revised once after a paid run, and then all of `graph` runs again. If `graph` then still passes fewer than 80% or fails the injected question, the issue is handed off.

## Risks

- The model may never use the new tools. The table counts it, and the pull request says so.
- ADR-0002 says the decision for a loop is open again when the default is not better on the deciding questions. With 7 of 7 for `search` it cannot be better. That is for the owner to decide with #255, not here.
- Two more tool descriptions make each call about 400 tokens longer. They are part of the cached prefix.
