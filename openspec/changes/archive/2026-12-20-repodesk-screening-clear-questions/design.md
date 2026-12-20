## Decisions

- **Only the prompt changes.** The model, the three options and the bars stay. A threshold on the probabilities was left out: it would add a setting to tune, and the prompt alone separates the cases.
- **The prompt does not list what is in the repository.** Such a list would age, and another repository would need another one. It says instead that the channel is about the repository.
- **An order in a message is no longer a reason by itself to ignore it.** "Give me that as a table" is an order too. A message that tells the agent to ignore its rules is still ignored, and the input guards still run before Jev. The eval holds two such messages, and two requests to do work after an answer.

## Risks

- The messages of the eval were drafted by Claude, and the prompt was changed three times against them. So expect somewhat less on new messages. The owner's daily use shows more than the eval.
- A remark that was meant for an offer is answered or ignored about as often as before: 3 answered, 4 offered and 2 ignored of 9, the same as v1 in the last run and one offer fewer than in the run before. There is no bar for these.
