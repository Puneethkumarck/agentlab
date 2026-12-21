## Context

See the proposal. #97 is unmerged and changes `platform-core` telemetry classes; this change touches none of those files. No open pull request changes `platform-core`.

## Goals / Non-Goals

**Goals:** a second agent plugs in an answer type and a validator and gets the rest; agent 1 sends the model the same bytes as before.

**Non-Goals:** changing when a repair happens; an auto-configuration; workflows, which repair through `StageCaller`.

## Decisions

**D1. The state belongs to a run, not to a bean.** `RunAnswer<A>` holds the recorded answer, whether the repair is spent, and the validator, and travels in the tool context under a platform key. A validator often needs what the run has read (agent 1's sources, agent 3's links), so it is given per run. The manager and the reminder find it in the prompt and never see the answer's type.

**D2. The agent supplies the texts.** `FinalAnswerErrors` carries the agent's error code and the two fix texts. Their messages ("The final_answer arguments could not be read", "The reply ended without calling final_answer") are the platform's, as they name only the tool. `ToolErrorCodes` gets no new method, since the code is the agent's.

**D3. The agent records its own answer.** `FinalAnswerCallback.of` takes the description, the arguments type and a consumer of the arguments and the tool context. The agent maps its arguments to its answer there, so the platform needs no unchecked cast.

**D4. The reminder is a rule with two callers.** `FinalAnswerReminder` decides whether to remind and returns the messages to send. The framework loop calls it from an advisor inside the tool-calling loop; the hand-written loop calls it after it has counted and guarded the reply. Attaching the advisor to the hand-written loop instead would remind before the reply is counted.

**D5. An agent wires the repair with a `ToolCallingManagerDecorator` bean**, as agent 1 does today, so it stays inside the fence and the tool metrics.

**D6. Unreadable arguments are caught in the tool.** Spring's `FunctionToolCallback` converts the arguments outside its own error handling, so a conversion failure skips the exception processor and fails the run. Agent 1 answers 500 there today, although `research-api` promises a repair; its unit test mocked the tool manager and did not see it. `FinalAnswerCallback` catches that failure, forgets an answer given in an earlier turn, and rethrows it as the `ToolExecutionException` the agent's exception processor handles. The repair then replaces that result; once the repair is spent, the model gets the agent's coded tool error. This is the one change in agent 1's behaviour, and it brings it to its own spec.

## Risks / Trade-offs

- A text could change in the move without a replayed test noticing, since recordings are replayed without comparing requests → a research test first pins the tool's definition as a literal, and the business tests already hold both error texts.
