## Context

Each step sends all earlier tool results again, so tokens grow with the square of the steps. The run that failed used 121,840 tokens in 10 steps. The same pace gives about 310,000 in 16.

## Decisions

- **16 steps and 400,000 tokens, 120 seconds as before.** The failed run took 24 seconds for 10 steps, so 16 fit. Results of the full size on every step would pass 400,000 tokens, but then the notice comes first. `RunBudget`'s defaults and the other agents stay as they are.
- **A notice, not only a higher limit.** A higher limit alone moves the problem. The notice comes at the last three steps: one for a missing look-up, one for the answer, one for its repair. The first notice allows one round of look-ups and the later ones none, so the model cannot use up the step for the repair. Tokens and time end a run too, and a reply that crosses them is dropped even when it holds the answer (AG-L3: the budget comes before the goal). So the notice counts the steps that still fit, and it says "the last one" while that step still fits. A fixed share of the tokens came too late for large results: a step near the end can take a fifth of the budget.
- **An advisor adds the notice, and repeats it on later requests at the same place.** It sits between the reminder and the guard, and the run context holds the notices by the number of messages before them. A notice that is sent once and then left out changes the history: on Claude Opus 5.5 that makes later thinking invalid and can return a 400, and it would break a cache of the conversation. A decorator of the tool manager would have to put it behind the fencing, which expects the tool results last.
- **The notice is not in a tool result.** Results are data that the model must not obey. The prompt says that a notice comes outside the tags. A file that imitates one is inside them.
- **The notices are prompt files with a version**, like the other prompts, and the log line of a run names them.
- **No part answers.** The notice asks for the whole answer or for "not found" with the missing part. Forcing the `final_answer` tool on the last step was left out: it would push the model to answer without the facts.
- **A run can still reach a limit**, when the model ignores the notice. Then the fixed reply stays as it is, and no text of the model is posted.

## Risks

- A long run costs up to about $0.70, and the daily cap is $20. The prompt's rule to stop early works against it; the eval shows the cost per answer before and after.
- The screening may take more requests to do work as questions. New messages to ignore cover "draw a logo" and the like, and none may be answered.
