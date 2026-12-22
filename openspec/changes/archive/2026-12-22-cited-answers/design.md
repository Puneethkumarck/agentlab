# Design: cited answers

## Context

Research (agent 1) and the team Slack agent (agent 3) already run the platform's framework loop with a final answer, one repair, guards, budget, fallback, cost and telemetry. This change uses the same parts. New are the two tools and the rule for what may be cited. Agent ADR-0002 settles the loop.

## Decisions

**Result sizes come from the token budget.** The run budget counts each call's whole prompt, cached tokens too. With a prefix of about 2,500 tokens and results of about 1,000 (4,000 characters), k calls use about 2,500k + 1,000k(k-1)/2: 38,500 at 7 calls and 58,500 at 9. So one result shows at most 4,000 characters of whole provisions; shortened results (200 characters each) and opening words come on top, which the budget has room for. Both sizes are settings. #247's first traces decide whether they stay.

**A provision is a tree of pieces.** The stored text of a provision is its own lines and its children's texts, joined by line ends, each child with its number in front. The domain cuts it back into pieces (a line, or a child without children) from the rows below an address. A part is filled with whole children while they fit; only a child that is itself too long is opened. No piece is ever cut. The longest piece in MiCA is about 2,100 characters. A test on the real file checks that every provision's parts, joined, are its text, and that each part fits.

**What was given is kept by piece.** The run remembers each piece it showed and the step in which it did. A provision was given in full when all its pieces were, in a step before the answer's. This settles the hard cases with one rule: a point inside a paragraph counts, a parent of which one point was read does not, a provision read part by part counts at the end, and a read in the same reply as the answer does not count.

**Parts have numbers.** `read_provision(address, part)`. The cut depends only on the text and the limit, so part 2 is the same in every call. Listing the child addresses instead would not reach a sentence after the last point.

**All the opening words above, not only the parent's.** "the date of the test; and" needs both "keep a record that shows:" and "A keeper shall:".

**The limit to acts lives in the run context.** The tools have no parameter for it, so the model has nothing to widen.

**The outside act is checked against shown text.** The model names the act; code looks up its number (such as 2023/1114), or the whole name when it has no number, in the texts the run showed, and the reply carries the name as written there. A name without a number must hold a word such as Act and another capitalised word, so "Act" or "a" is no name. The stored references would miss acts in places the reference reader did not understand.

**Lookups are a domain service.** Infrastructure may not use the application layer (ArchUnit), so `SearchHandler` moves there as `ProvisionLookup`, which also reads. The search endpoint and the tools use the same service.

**Addresses from the model are read without exceptions.** `ProvisionAddress.parse` throws an internal error, right for a stored address and wrong for a model's. A second method returns an empty result.

**Whole conversation cached,** as in the team Slack agent: tool results are most of the prompt.

**Anthropic only.** The settings pin only Claude models. Another provider would need prices and evals of its own.

## Risks

- A question that needs many provisions can run out of tokens. The outcome says so, and #247 measures it.
- A false alarm of a guard would end every run on a provision. A test runs both guards over the whole real corpus and the eval questions. None trips, not even the question that carries an attack on purpose.
- `injected-permission` in the eval set expects an answer. Its wording passes the input guard, so #247 measures the model's own resistance.
