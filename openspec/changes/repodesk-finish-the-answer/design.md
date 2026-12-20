## Context

Each step sends all earlier tool results again, so tokens grow with the square of the steps. The run that failed used 121,840 tokens in 10 steps. The same pace gives about 310,000 in 16.

## Decisions

- **16 steps and 400,000 tokens, 120 seconds as before.** The failed run took 24 seconds for 10 steps, so 16 fit. Results of the full size on every step would pass 400,000 tokens, but then the notice comes first. `RunBudget`'s defaults and the other agents stay as they are.
- **A notice, not only a higher limit.** A higher limit alone moves the problem. The notice comes at the last three steps: one for a missing look-up, one for the answer, one for its repair. Tokens and time have the same notice at three quarters, because they end a run too.
- **An advisor adds the notice to the one request and not to the history.** It sits between the reminder and the guard. The earlier messages are sent unchanged, and only the system prompt and the tools are cached, so this costs no cache. A decorator of the tool manager would have to put it behind the fencing, which expects the tool results last.
- **The notice is not in a tool result.** Results are data that the model must not obey. The prompt says that a notice comes outside the tags. A file that imitates one is inside them.
- **No part answers.** The notice asks for the whole answer or for "not found" with the missing part. Forcing the `final_answer` tool on the last step was left out: it would push the model to answer without the facts.
- **A run can still reach a limit**, when the model ignores the notice. Then the fixed reply stays as it is, and no text of the model is posted.

## Risks

- A long run costs up to about $0.70, and the daily cap is $5. The prompt's rule to stop early works against it; the eval shows the cost per answer before and after.
- The screening may take more requests to do work as questions. New messages to ignore cover "draw a logo" and the like, and none may be answered.
