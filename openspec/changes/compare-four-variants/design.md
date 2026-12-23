# Design

**Two sets of questions, each in runs of its own.** The harder questions are those whose kind in the key is "two references", "date" or "near-miss". A run holds exactly the first questions or exactly the harder ones. Asking the 12 apart keeps each run under its $3 cap and lets the nine saved runs of 22 December be used again as they are. Going on with such a run would mix the sets, pay for the 12 again and put them under the old day, so the eval refuses it. A question's passes are counted over the three runs of its set, so no run of one set has to be paired with one of the other.

**Why the nine runs may be used again.** They were made on the branch that became #307. From there to the first paid run of this change, `git diff` shows no change to the prompts, the tool definitions, the model options, the search or the corpus, and Spring AI and the Anthropic SDK keep their versions. #310 moved the building of `graph`'s requests from `ToolLoop` to `LoopRequests`; its test compares every request of the two loops byte for byte, and the old and the new code of `graph` were compared the same way. The recorded system and user texts of all 37 questions are the same in a `graph` run of 22 December and a `langgraph` run of 23 December. The other changes save and restore runs, which these three variants do not do, and change how credentials and e-mail addresses are detected, which can only make the guard refuse a question; it refused none in any run. The recordings do not hold the tool definitions, so for those the unchanged code is the evidence.

**No new option to ask a set.** `--only` with the ids does it, and writes no row of `results.md`, which stays the table of whole runs.

**The rules, in words that cannot be read two ways.**

- `langgraph` counts as equal when it passes at least as many questions as `graph` less one, over all questions, and passes every deciding question that `graph` passes, of all 17. It never becomes the default by this.
- `graph` against `search` looks at the six new deciding questions only. More for `graph`: the measurement supports the default. More for `search`: the owner decides again. A tie: nothing changes.

The older rule, over all deciding questions, is answered in ADR-0002 and leaves the report. The table still shows those questions.

**Lines of code are counted by one rule from a fixed list.** A line counts unless it is blank or a `package` or `import` line, in the main code and the migrations. The list holds the files that only one of the two variants uses. For `graph` that is its loop; Spring AI brings the rest. For `langgraph` it is the loop, with saving, resuming, branching and deleting beside it, counted apart, since `graph` has none of those. Files both use, such as the tools, the prompts and the few branches in shared classes, are left out and the report says so. The loop of `langgraph` also uses three methods of `LoopRequests` that `graph` does not, so its count is a lower bound.

**The check of restored reasoning stops the run by itself.** A wrapper around the model lets calls through until a request carries reasoning from an earlier reply, then fails the call with an error that is no outage, so the platform neither repeats it nor asks the fallback model. By then the step before is saved. A second application on the same database asks again with the same ID. The check passes only when

1. the first resumed request equals the one that was stopped, message by message and part by part, signatures included,
2. the pinned model itself answered every call, before the stop too. The fallback model gets the request without the first model's reasoning, so its answer would prove nothing, and
3. the run ended with an answer.

A question whose reply carries no reasoning proves nothing, so the check then says to name another. A timeout as the way to stop would be a race.

**It is part of the eval task,** because that is the paid task an agent may run under an issue's cap. It is the one place where the eval sends a `savedRunId`; runs that are graded still send none.

**The paid runs go one after another.** Time is compared, and the nine older runs were made that way.
