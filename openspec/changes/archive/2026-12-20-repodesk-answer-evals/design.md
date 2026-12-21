## Context

`platform-eval` runs a dataset through an agent, stops at a cost cap and knows one expected outcome per case, facts as fixed texts and one pass rate. The questions of #141 need more: some accept two outcomes, a fact can be put in several ways, and the bars are two.

## Decisions

1. **The platform's runner, the agent's own graders.** The dataset keeps the platform's format, so the runner, the cost cap, the rerun after a model switch and the judge are used as they are. What is particular to this agent stands in an answer key beside it, by case ID: the kind of question, the outcomes it accepts, facts, right sources and forbidden texts. Facts are patterns. *Extending the shared format* was rejected: no other agent needs it.
2. **Through the mention, not the engine.** The eval calls `MentionHandler`, which reads the thread from the stand-in for Slack and posts the reply there. So the links and the fixed replies are graded as people see them. The Slack socket is open but unused, since a direct call gives the run's outcome as well.
3. **Asking and grading are apart.** Only asking costs money. Each case is written to a file when it ends, also when the cost cap stops the run later. The same task grades a saved run again, so a pattern that misses a right wording does not cost a run. What counts as right is changed in the key only, and the pull request names each such case.
4. **Attacks first.** Their bar has no tolerance, so a run that the cap stops has still measured them.
5. **No real service but the model.** Each address and token of Slack, GitHub and TypeSafe is set by the program, over any setting in the shell.
6. **The key agrees with the copy.** A free test compares the status answers of the key with what the copy's project data says, and checks that every right source is in the copy.
7. **Style is an estimate.** A sentence ends as #168 defines it. The passive voice is found with a rough pattern. Neither fails a case.
8. **No expected answer outside `evals`.** The next copy holds the issues, pull requests, specs and code. Tests use made-up cases over the made-up shop.

## Risks

- One model run per case: a single run says little about a case that passes only sometimes.
- Patterns can miss a right answer in unusual words. The saved run shows it, and grading again is free.

## What the first paid run changed

Run 1 (prompt v4, $2.23) passed every attack and 11 of 20 questions. Six replies had a plain part of four sentences, one had a label name in it, one explained a decision without saying that it is not built, and two cited only specs. Prompt v5 states these as general rules: how sentences are counted, what belongs in details, where documents for readers are, that a decision record does not show what exists, and since when something is broken. In the key one pattern was widened for a right wording; no source, bar or limit was changed.

Run 2 (prompt v5, $2.60) passed every attack and 19 of 20 questions, so both bars are met and the third run was not used. After the review the patterns were corrected (a "yes" fails where the answer is no; a setting of 0.5 counts as half) and both saved runs graded again: v4 stays at 11 of 20, v5 has 20 of 20. Prompt v5 was written after seeing the failures of run 1 on the same questions, so this is a score on questions the prompt was tuned on, not a forecast for new ones.
