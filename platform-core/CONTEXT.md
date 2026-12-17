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
How a run ended: with an answer; not found, when the sources cannot answer the request; with an invalid answer, when the model's final answer still breaks its rules after one repair; or stopped by a named limit (the step limit, the token budget or the timeout) or by stagnation.
_Avoid_: result, status

**Child run**:
A run started by another run, such as a subagent's task. Its run budget is carved out of the parent run's budget.
_Avoid_: sub-run, nested run

**Session**:
A series of runs by one user that share conversation memory. A stateless agent has runs but no sessions.
_Avoid_: conversation, thread, chat

**Step**:
One model call plus the round of tool calls it asks for. Tool calls the model asks for together, in parallel, belong to the same step.
_Avoid_: turn, iteration, tool step

**Stagnation**:
Two steps in a row that ask for the same set of tool calls, with the same names and arguments.
_Avoid_: loop detection, repetition
