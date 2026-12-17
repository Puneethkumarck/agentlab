# Design

## Context

`FrameworkLoopResearchAdapter` builds the prompt, runs the framework loop with `FinalAnswerReminderAdvisor` and `RunBudgetAdvisor`, and resolves the run (a recorded final answer wins over a stop, #8). Tools run through the `ToolCallingManager` bean, which `ToolCallingConfiguration` wraps in `RepairingToolCallingManager`. Spring AI 2.1's `AnthropicChatModel` only resolves tool definitions; tool execution happens in `ToolCallingAdvisor`, which `ChatClient` auto-registers unless the request sets `AdvisorParams.toolCallingAdvisorAutoRegister(false)`.

## Goals / Non-Goals

**Goals:** a hand-written loop of about 40 lines with the same behaviour as the framework loop; one switch; every business scenario under both.

**Non-Goals:** evals of either loop (later issue), streaming, approvals.

## Decisions

1. **Stop rules in the loop, not the advisor.** AG-H5 and AG-L say a hand-written loop applies the run-package rules itself. The loop calls `RunContext.beforeModelCall()` before each call and `afterModelCall(tokens, step)` after each reply, before running the reply's tools, so "budget before goal" holds and a stopped reply's tools never run. `RunBudgetAdvisor` is not attached, so no call counts twice. The reply-to-step and token functions move from the advisor into `platform-core`'s public `ModelReplies` (AG-H4: no copy in the agent).
2. **Tools through the shared manager.** The loop builds one `Prompt` (messages plus options carrying the tool callbacks and the run's tool context) and passes that same prompt to the model call and to `toolCallingManager.executeToolCalls(prompt, reply)`. Repair (0108), tool errors and unknown tools (0106) therefore work exactly as in the framework loop, and the history the manager returns (instructions, the unchanged assistant message, tool results) becomes the next messages.
3. **Ending.** The loop ends when the tool result says `returnDirect` (the same rule `ToolCallingAdvisor` uses, so a valid `final_answer` beside another tool also makes one more call under both loops), when a reply has no tool calls, or on a stop.
4. **Reminder in the loop.** A reply with no tool calls, no recorded final answer and the repair still unused gets the assistant message and the reminder (the existing `FinalAnswerReminderAdvisor` constants, as a user message) appended, and the loop goes on; that extra call is a counted step.
5. **Shared prompt and outcome.** `ResearchPrompts` (package-private component) loads and logs the versioned prompts and renders the system and user text; `ResearchRunContext.outcome(validator)` resolves the run (final answer, then stop, then invalid answer). Both adapters use them; model provider exceptions map to `ModelServerException` in both.
6. **Selection.** `ResearchProperties.Loop { FRAMEWORK, HAND_WRITTEN }` bound from `research.loop` (relaxed binding takes `hand-written`), defaulting to `FRAMEWORK` when absent; an unknown value fails binding. `ResearchEngineConfiguration` exposes the `@Primary ResearchEngine` by switching on it.
7. **Both loops in the business suite.** `agents/research/build.gradle` registers `businessTestHandWrittenLoop`, a `Test` task over the business-test classes with system property `research.loop=hand-written`, and `check` depends on it. Later scenarios join both runs without opting in. Tests that set `research.loop` explicitly would override it; none do.

## Risks / Trade-offs

- [Twice the business-test time in `make check`] → acceptable; the suite is seconds of WireMock calls per context.
- [Both adapters are beans in every context] → both are cheap; only the selected one is used.
