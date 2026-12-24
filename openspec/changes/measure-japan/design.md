## Context

The last comparison asked each of the 49 questions in three runs of each variant, and a question passed when it passed in two of three. Those runs are saved on the owner's machine. `compareVariants` needs three runs of all four variants, and a run asked with `--only` writes no table.

## Goals / Non-Goals

**Goals:** the same measure as last time, for the default variant only; a report that can be made again from saved runs for free; the same command for the acts of #391 and #392.

**Non-Goals:** comparing the variants again; changing a prompt, a question or its key because of a result.

## Decisions

**Three passes over all 61 questions, the first one whole before the second starts.** One pass could not tell a lost question from chance. Going by the earlier runs ($0.05 a question with the judge), three cost about $10. Each pass is two runs: the questions that name no jurisdiction, then the others. So each run stays under the eval's own limit of $3.

**A run starts only when what is spent plus $3 is at most $15.** The eval stops a run at $3, so this holds however dear a question gets.

**The report takes any number of results, as long as it is the same for every question,** and a question passes when more than half of them passed. If the money ends early, there is still a report.

**Which questions name no jurisdiction.** ADR-0007 counts twelve and does not list them. The report applies a rule that anyone can check: a question names a jurisdiction when it holds the name of a country, a union or its member states, an authority or an act. A currency does not count, because the prompt says that a home of a currency is only mentioned. By this rule 22 of the 49 and one on Japan name none. The prompt also lets a legal term that only one jurisdiction has point to it. 17 of the 23 hold such a term ("e-money token"), and the table marks them, so 6 are open to every jurisdiction.

**What the numbers cannot separate.** Since the last comparison both the acts and the prompt changed (#385). A difference can come from either, and the report says so.

**Answers are also read.** No grader sees that an answer leaves a jurisdiction out or adds one. The report names the acts each answer cites, and `custody-loss` and `giveaway-wallet` are read by hand.

## Risks / Trade-offs

- More tokens may take a run over the eval's limit of $3 → each pass is two runs, and the first one shows the size.
- A question may pass less often → it is explained and brought to the owner, not repaired here.
