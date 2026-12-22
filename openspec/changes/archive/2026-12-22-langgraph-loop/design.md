## Context

`ToolLoop` hands the whole loop to Spring AI's `ToolCallingAdvisor`. All of our advisors sit inside that loop (order `DEFAULT_ORDER` + 1 to + 20), so each runs once per model call: final-answer reminder, guard, run budget, cost, fallback. A trial with LangGraph4j 1.9.15 showed that its Spring AI serializer loses reasoning parts, that its tool service bypasses our `ToolCallingManager`, that steps run on threads of its own unless told otherwise, and that it wraps exceptions and has a step limit of its own (25).

## Goals / Non-Goals

**Goals:** the same requests and outcomes as `graph`; a state that survives the serializer.

**Non-Goals:** saving, resuming or an ID in the API (#311, #312); a paid run or a change to `comparison.md` (#317); other prompts or tools.

## Decisions

- **Two steps and two branches.** `ask` calls the model; with a tool call in the reply the graph goes to `lookUp`, otherwise it ends. `lookUp` runs the tools and goes back to `ask`, unless the tool manager says that the run is over (`returnDirect`, or the second invalid answer).
- **One model call is a `ChatClient` call with the same advisors as `ToolLoop`,** and Spring AI's own loop switched off for it. The request (system prompt, user prompt, options, tools, advisors) is built in one place that both engines use, so they cannot drift apart. The hand-written loop of agent 1 repeats the advisors' work by hand; that is not needed here.
- **The state holds what Spring AI's loop would hold:** the messages, without the reminder. The reminder is kept in `RunAnswer` and put back by its advisor, so a copy in the state would send it twice.
- **Tools run through the injected `ToolCallingManager`,** never the library's tool service, so repair, fencing, metrics and unknown names stay as they are.
- **The run's own objects travel in the `RunnableConfig`,** not in the state (they cannot be serialized) and not in a step's closure (one compiled graph serves all runs).
- **Our own serializer for assistant messages** writes all parts as JSON. Copying of the state between steps stays on, although it could be switched off: #311 depends on it, and with it off the tests would prove nothing.
- **Steps run on the caller's thread** (`emitterExecutor`), so spans nest and the run's records are written where they are for `graph`.
- **The library's step limit is set above the run's budget,** from `regulation.run.max-steps`. Only the budget ends a run.
- **The library's exception layers are taken off** before `AnswerAdapter` maps the cause, so clients get the same codes.
- **`langgraph` has no prompt version of its own.** It uses that of `graph` in code; a second setting could differ by mistake.
- **The architecture rule goes into the shared rules,** beside Spring AI and the provider SDKs, so later agents get it as well.
- **The comparison names its three variants.** Its requirement of three runs each is not relaxed. A saved run of `langgraph` is refused until #317.

## Risks / Trade-offs

- [A copied message is no longer equal to the original, which breaks the check for the fallback model's own reasoning and the recorded history] → a test compares messages after a copy, and one conversation on the fallback model is compared request by request.
- [The library is built against Spring AI 2.1.0, we use 2.1.1] → the business tests of `graph` also run on this variant.
- [A test of the step limit that passes for the wrong reason] → it uses more steps than the library's default allows.
