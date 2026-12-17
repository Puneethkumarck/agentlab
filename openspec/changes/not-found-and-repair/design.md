## Context

The framework loop is Spring AI's `ToolCallingAdvisor`. `ChatClientAutoConfiguration` builds it around the `ToolCallingManager` bean. `final_answer` is a `returnDirect` tool, so the loop ends as soon as it runs. Spring AI reads `returnDirect` from tool metadata before the tool executes, and `ToolContext` carries no conversation history. A repair therefore cannot be decided inside the tool, and a second `ChatClient` call would lose the conversation.

## Goals / Non-Goals

**Goals:** a not-found outcome that names the missing part; one repair inside the same loop; a 400 before any model call for an empty or oversized question.

**Non-Goals:**
- budgets and step caps (#8);
- the hand-written loop, which will apply the same rule in its own code.

## Decisions

- **Repair by decorating the `ToolCallingManager`.** `RepairingToolCallingManager` wraps the delegate's `executeToolCalls`. When the turn's tool responses include `final_answer`, whether or not the result is `returnDirect` (Spring AI ANDs it across the turn's tools), it reads the run's `RunContext` from the prompt's tool context and validates the recorded final answer.
  - If the answer is invalid and the run has not been repaired yet, the decorator:
    1. marks the repair;
    2. clears the recorded answer;
    3. replaces that `final_answer` tool response with `{"error":{"code":"AGL-RES-0108","message":"<problems>","fix":"..."}}`;
    4. returns the history with `returnDirect=false`.
  - The advisor then calls the model again with the error, keeping the same conversation and run budget.
  - Otherwise the result passes through unchanged.
  - A `BeanPostProcessor` wraps the `ToolCallingManager` bean. The fallback resolver and the limits Spring AI configured on it stay as they are.
  - This keeps the framework loop the default (AG-H5) and needs no second model client.
- **Reply without a final answer.** `FinalAnswerReminderAdvisor` sits just inside the `ToolCallingAdvisor` (order `DEFAULT_ORDER + 1`), so it sees every model call of the loop. When a reply has no tool call, no final answer is recorded, and the run has its repair left, it calls the model once more with the reply and a user message carrying the `AGL-RES-0108` error. The run gets one repair in all.
- **Final-answer shape.** `FinalAnswerArguments` gains `notAnswerable`, and domain `FinalAnswer` gains `@Nullable missingPart`. A blank value counts as absent; the `FinalAnswer` constructor decides this, not the mapper. A missing part over 200 characters fails validation.
  - With a missing part, `ReportValidator` requires no answer text and no citations: a half answer is never returned beside "not found".
  - Without one, the existing rules apply: an answer, at least one citation, and every citation pointing at a source fetched in the run.
- **Outcome.**
  - `RunOutcome.NOT_FOUND`, and `ResearchRun.NotFound(runId, missingPart)`.
  - The API keeps one shape: `ResearchResponse` gains a nullable `missingPart`, set only for `NOT_FOUND`, which also carries `errorCode` `AGL-RES-0005`.
- **Request limits.**
  - `AskQuestionRequest.question` is `@NotBlank @Size(max = 2000)`.
  - The existing handler turns a failed constraint into 400 `AGL-RES-0003` before the engine is called.
- **Prompt `research-system` v4.** It says:
  - when a part of the question cannot be answered from tool results (outside the three sources, or a source has nothing), call `final_answer` with only `notAnswerable` naming that part, even when other parts were answered;
  - a final answer rejected with `AGL-RES-0108` should be fixed as the result says.
