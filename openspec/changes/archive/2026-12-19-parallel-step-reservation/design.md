## Context

`RunContext` is shared by every call of a run and its methods are synchronized, so each is atomic alone. `beforeModelCall` reads the step count and `afterModelCall` raises it, with the model call between them. `PayloadRecorder` asks `RunContext.firstUnrecordedMessage` which messages are new; it compares with the last prompt recorded, whichever call that was.

## Goals / Non-Goals

**Goals:** with more parallel calls than steps left, exactly the remaining number go out; a full record per workflow call; no change to research's stop order, outcomes or history.

**Non-Goals:** an exact token budget under parallel calls. Tokens are known only after a reply, so calls already in flight can take a run past its token budget; the step cap and the timeout bound by how much.

## Decisions

**Reserve by counting.** `reserveStep()` applies the before-call rules and, when none stops the run, raises the step count under the same lock. It is renamed because calling it twice now takes two steps. Alternatives: a semaphore beside the counter (two sources for one number), or a reservation object to commit or release (a caller that forgets to release leaks a step, and nothing needs to give a step back).

**A failed call keeps its step.** The call was sent, retries and all, so the run spent the attempt. Giving the step back would let a run whose calls keep failing try without end. It adds no tokens, since a failed call reports none. Retries of a call, and its move to the fallback model, stay inside the one step.

**A refused reservation stops the run.** As today, the first call past the cap sets `STEP_LIMIT`. Replies of calls still in flight then add their tokens and cost, and the budget advisor discards them, since the run has ended without an answer (ADR-0003). A workflow therefore gets a cap that covers its designed calls.

**A workflow is a run with no goal tool.** `startWorkflow` leaves the goal tool out, and `goalTool()` returns an `Optional`. One fact then decides both differences: the stop rules skip goal met and stagnation (ADR-0003 says a workflow cannot stagnate), and the recorder keeps whole prompts. Alternatives: a made-up tool name, which hides the difference, or a separate flag, which could contradict the goal tool.

**Whole prompts, also for a repair.** A repair repeats the stage's messages in its record. That costs some log volume and lets each record be read alone, whatever order parallel calls finish in.

## Risks / Trade-offs

- A caller that reserves and then never calls the model loses a step. Only the budget advisor and research's hand-written loop reserve, each right before its call.
- Workflow history repeats the system prompt in each record. Payloads are log records, not span attributes (ADR-0002), so spans stay small.
