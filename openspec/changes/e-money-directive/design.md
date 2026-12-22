# Design

## Context

A trial with the unchanged parser read the directive whole: 24 articles, 125 references, 4 defined terms. Eleven of MiCA's references that led outside now lead into the directive. Of the directive's own references, 15 were not understood.

## Decisions

**The key is `emd`,** short like `mica`, since the model writes it in every citation.

**Three forms are taught, the rest stays reported.** `emd:6(4)` and `emd:16(1)` name provisions the directive has, so they must resolve. "Thereof" is the most common of the others. The directive's Articles 19 and 20 change other laws, and what they quote without naming an act must not lead into the directive, so those stay not understood. Where a quoted text names the directive by its number, as in Article 19(2), it does lead there.

**No new kind for a provision that is missing.** The existing rule records it as not understood, with its text, and the report lists it. Neither act holds such a reference today, so made-up acts test it.

**A wrong target is worse than a missing one.** Counts cannot show it. All of the directive's references that resolve, and MiCA's that moved, are read once against the text. The 40 hand-checked references must stay right.

**The parser version rises,** so a stored corpus is read again.

**Questions first.** The new questions, their key and their marks are committed before the retrieval report runs with two acts. They are ordinary questions about the law. Questions built to be hard for search are the owner's open decision.

**One paid run.** The four new questions and the three old ones on interest, redemption and deposits come first, since the directive now has similar provisions. The old question on payment services joins them: the directive names the older Directive 2007/64/EC, and the key expects the newer one. They are read by hand, then the rest is asked. The bar is 80%. Below it the issue goes to the owner, not to tuning.

## Risks

- The directive's rules on redemption fees and interest resemble MiCA's but differ. MiCA replaces some of them for e-money tokens. The model may cite the directive where MiCA governs.
- More provisions compete for the same 8 search results, so old questions can get worse.
