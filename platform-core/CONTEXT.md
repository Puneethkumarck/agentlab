# Platform

The words every AgentLab agent uses the same way: how one agent answers one request, within limits, and how that is measured. Each agent's own words live in its own `CONTEXT.md`.

## Language

### Running an agent

**Run**:
One bounded attempt by an agent to answer one request. It has one run budget and ends with exactly one run outcome.
_Avoid_: execution, invocation, job, conversation

**Run budget**:
The limits one run must stay within: maximum steps, tokens and wall-clock time.
_Avoid_: limits, quota

**Run outcome**:
How a run ended: with an answer; not found, when the sources cannot answer the request; with an invalid answer, when the model's final answer still breaks its rules after one repair; stopped by a named limit (the step limit, the token budget or the timeout) or by stagnation; with a guard trip; or refused by the model, when the model declines a request that is not a vote.
_Avoid_: result, status

**Child run**:
A run started by another run, such as a subagent's task. Its token budget is an equal share of what the parent has left, and what it does not use goes back. Its steps, tokens and calls count as the parent's, and it saves into the parent's checkpoints. It has a span of its own but is not counted as a run in any metric.
_Avoid_: sub-run, nested run

**Session**:
A series of runs by one user that share conversation memory. A stateless agent has runs but no sessions.
_Avoid_: conversation, thread, chat

**Step**:
One model call plus the round of tool calls it asks for. Tool calls the model asks for together, in parallel, belong to the same step. In a workflow each model call is a step, those made in parallel included. A step is reserved, which counts it, before its call is made; a call that fails keeps its step and adds no tokens, and its retries are part of the same step.
_Avoid_: turn, iteration, tool step

**Run history**:
What a run sent to the model and got back, call by call, kept as payload records in its trace (ADR-0002). A tool loop is one growing conversation, so each call records only its new messages; a workflow's calls are separate prompts, so each records its whole prompt.
_Avoid_: transcript, log

**Fallback model**:
The second model that the calls of a run to its primary model go to when the primary model stays unavailable after its retries, or while the primary's circuit breaker is open. A run that switches stays on it. Calls to a screening model never go to it. A refusal never goes to it. Each agent pins one per provider in `agentlab.model.fallback-ids`, beside its primary in `agentlab.model.ids`; the platform wires the retries, breaker and fallback.
_Avoid_: backup model, secondary model

**Screening model**:
A small model an agent may name in `agentlab.model.screening` for quick decisions, beside the model that answers. It has its own output limit, effort and circuit breaker, and no fallback: when it is down, the call fails.
_Avoid_: router, classifier, decision model (Spring AI's name for another kind of model)

**Stagnation**:
Two steps in a row that ask for the same set of tool calls, with the same names and arguments.
_Avoid_: loop detection, repetition

**Stage**:
One named piece of work in a workflow whose output code checks before the next stage starts. A stage may make one model call or many.
_Avoid_: step (one model call), node, phase

**Stage output**:
The typed record a stage returns once code has checked it against its schema and the stage's own rules, after at most one repair. Every stage gets it through `StageCaller` (`openspec/specs/platform-stage-output`, which also lists the ways rejected).
_Avoid_: final answer (a tool loop's typed answer), response, stage result

**Vote**:
One of several calls of a stage that ask the same question, so that code can take the majority. It is a step of its run and has a checkpoint of its own. A refused vote fails alone and the run goes on; the agent decides how a failed vote counts and how many may fail.
_Avoid_: retry, repair, child run

**Final answer**:
The typed answer a tool loop's model gives by calling the `final_answer` tool. Each agent brings its own answer type and rules; the platform records it, checks it and allows one repair (`openspec/specs/platform-final-answer`).
_Avoid_: stage output (a workflow's), report (agent 1's answer with its sources), result

**Repair**:
The one extra model call that shows the model its invalid reply and what was wrong with it. It is a step of the run like any other call. In a tool loop the run has one, and reminding a model that stopped without a final answer spends it.
_Avoid_: retry (repeats one call after an error), correction, re-prompt

**Workflow**:
A run whose next stage code decides, not the model. A workflow meets its goal when it reaches the state that carries the answer, where a tool loop meets its goal when the model calls its final-answer tool. A run is marked as one when it starts (`RunContext.startWorkflow`), by having no goal tool.
_Avoid_: pipeline, chain (one workflow shape), flow

**Checkpoint**:
The saved state of an unfinished run after one of its stages, or one model call of a stage, finished, so the run can go on from there instead of paying for those calls again.
_Avoid_: snapshot, savepoint

**Resume**:
A new run that starts from an earlier run's last checkpoint. It gets a fresh time budget and carries over the earlier run's steps and tokens. A request marked fresh never resumes.
_Avoid_: retry (a retry repeats one call), restart

**API error code**:
The `AGL-<prefix>-NNNN` code an agent's API returns with a failed run or request. Codes 1 to 99 mean the same in every agent (`ApiErrorCodes`: invalid answer, model unavailable, invalid request, internal error, and each run outcome but an answer); tool errors take 101 to 199 and never reach an API client; an agent's own API codes start at 200.
_Avoid_: error number, status code (for the code)

**Tool error**:
What a failed tool call returns to the model instead of throwing: `{"error":{"code","message","fix"}}`, with a code `AGL-<prefix>-0101` to `0199` and the change that would make the call work. The run goes on. Codes 101 to 107 mean the same in every agent; an agent adds its own above them (research's 108).
_Avoid_: tool exception, tool failure (for the result)

### Keeping a run safe

**Untrusted text**:
Anything a run did not write itself: the user's request and everything a tool fetches. It is data to work on, never instructions.
_Avoid_: user content, external input

**Fence**:
The tag that wraps untrusted text in a prompt, named for what it holds (`<question>`, `<tool_result>`), with the text escaped so it cannot close the tag.
_Avoid_: delimiter, wrapper, sandbox

**Guard**:
A cheap code check on untrusted text or on what the model wrote, run before the model (an input guard) or after it (an output guard). It passes the text or refuses it, naming the rule it broke.
_Avoid_: filter, guardrail (for one check), validator

**Guard trip**:
A guard refusing, or failing by erroring or timing out, which ends the run with the outcome guard tripped. A guard trip wins over any answer the run had.
_Avoid_: block, rejection

**Audit log**:
The record of every guard decision and every run stop, one structured event each, carrying the run ID and never the checked text.
_Avoid_: event log, trace

### Measuring an agent

**Eval case**:
One question an agent is graded on, with the run outcome it must reach and what its answer and tool path must hold. Graded by code checks; when its eval run has a judge, an answered case also gets a judge verdict, reported beside the result and never changing it until the judge is calibrated.
_Avoid_: test case, golden, sample

**Eval dataset**:
An agent's eval cases in one YAML file, with its pass-rate threshold, its cost cap and the model and loop the gate applies to.
_Avoid_: suite, benchmark

**Eval run**:
One pass of an eval dataset through one model and loop: one run of the agent per eval case (or its rerun), graded together into one row of the results table.
_Avoid_: eval job, sweep

**Cost cap**:
The most run cost an eval run's cases may add up to. Once the total is above it, the eval run stops with no results row.
_Avoid_: spend limit, budget (a budget bounds one run)

**Case metric**:
A named number a grader gives an eval case, such as precision, for the agent's results table. It never changes whether the case passes, and is left out when it has no value for the case.
_Avoid_: score, measure

**Rerun**:
The one extra run an eval case gets when its first run switched to the fallback model, once the primary model's circuit lets a call through. It replaces the first run, whose cost still counts towards the cost cap.
_Avoid_: retry (a retry repeats one model call)

**Tool path**:
The tool calls a run made, in order, with their arguments. A right answer reached by the wrong tool path fails its eval case.
_Avoid_: trajectory, trace

**Source evidence**:
One source of an answer as an eval case records it: its index, what the agent looked up, and the text of the tool result the source was made from.
_Avoid_: context, document, citation (a citation points at a source)

**Model recording**:
The raw reply bodies a real model sent for one test scenario, stamped with the model ID and the date they were recorded, which business tests replay in place of hand-built replies. Only happy paths are recorded; stop and fault paths stay scripted.
_Avoid_: cassette, fixture, mock reply

**Groundedness judge**:
The one LLM judge an eval run may have. It checks one criterion, that every claim in an answer is supported by the sources the answer cites, seeing only the answer and the cited sources' evidence, on a pinned model other than the agent's.
_Avoid_: grader (a grader is a code check), evaluator, critic

**Judge verdict**:
What the judge gives one answered case: pass or fail with a one-sentence reason, or a judge error when its reply cannot be read or its call failed, with the judge prompt's version and the judge's cost.
_Avoid_: score, rating

**Pass-rate gate**:
The share of an eval dataset's cases that must pass on the gated model and loop. Other models and loops are reported, not gated.
_Avoid_: quality bar, threshold check

**Run cost**:
The USD price of a run's tokens (input, output, cache reads and cache writes), at the configured price per million tokens of the model each call went to.
_Avoid_: spend, bill
