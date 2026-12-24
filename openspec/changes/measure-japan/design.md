## Context

The last comparison asked each of the 49 questions in three runs of each variant, and a question passed when it passed in two of three. Those runs are saved on the owner's machine. `compareVariants` needs three runs of all four variants, and a run asked with `--only` writes no table.

## Goals / Non-Goals

**Goals:** the same measure as last time, for the default variant only; a report that can be made again from saved runs for free; the same command for the acts of #391 and #392.

**Non-Goals:** comparing the variants again; changing a prompt, a question or its key because of a result.

## Decisions

**Three runs of all 61 questions.** One run could not tell a lost question from chance. Going by the earlier runs ($0.044 a question, and the judge), that is about $10. The three sets stay in runs of their own, as before, so each stays under the eval's own limit of $3. Before each run, what is spent plus the most that run may cost must fit under $15.

**Which questions name no jurisdiction.** ADR-0007 counts twelve and does not list them. The report applies a rule that anyone can check: a question names a jurisdiction when it holds the name of a country or a union, its currency, an authority or an act. Without one of those it names none, although a term such as "e-money token" may still point to one law. By this rule 20 of the 49 and one on Japan name none. They are asked first, and their tokens are set against the limit of a run.

**What the numbers cannot separate.** Since the last comparison both the acts and the prompt changed (#385). A difference can come from either, and the report says so.

**Answers are also read.** No grader sees that an answer leaves a jurisdiction out or adds one. The report names the acts each answer cites, and `custody-loss` and `giveaway-wallet` are read by hand.

## Risks / Trade-offs

- More tokens may take a run over the eval's limit of $3 → each set is a run of its own, and the first run shows the size.
- A question may pass less often → it is explained and brought to the owner, not repaired here.
