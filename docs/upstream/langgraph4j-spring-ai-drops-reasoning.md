# LangGraph4j 1.9: the Spring AI module's state serializer drops the reasoning parts of an assistant message

## Summary

`SpringAIStateSerializer` writes an `AssistantMessage` as its text, metadata and tool calls. Since Spring AI 2.1 a message is a list of parts, and the reasoning parts, with the signature the provider needs back, are not written. The state is copied through the serializer between nodes, so the reasoning is lost after the first node, even without a checkpoint saver.

## Versions

| Component | Version |
| --- | --- |
| LangGraph4j (`langgraph4j-core`, `langgraph4j-spring-ai`) | 1.9.15 |
| Spring AI (the module is built against 2.1.0) | 2.1.1 |
| Spring Boot | 4.2.1 |
| Java | 25 |
| Call path | blocking, `CompiledGraph.invoke` |

## What the input is

An assistant message as Spring AI builds it from an Anthropic reply with extended thinking: a `ReasoningPart` with an `OpaquePayload` that holds the signature, then a `ToolCallPart`. Anthropic asks for the thinking blocks of a tool-use turn to be [passed back unchanged](https://platform.claude.com/docs/en/build-with-claude/extended-thinking).

## What the library does with it

Read from the 1.9.15 bytecode: `org.bsc.langgraph4j.spring.ai.serializer.std.AssistantMessageSerializer` writes the text, the metadata and the tool calls, and reads them back into a new message.

| | Expected | Actual |
| --- | --- | --- |
| `getParts()` after a copy | equal to the original | no `ReasoningPart` |

## How to reproduce

Put an `AssistantMessage` with a `ReasoningPart` and a `ToolCallPart` into a state map and call `new SpringAIStateSerializer<>(AgentState::new).cloneObject(map)`. `getReasoning()` of the copied message is empty.

## Impact

A loop that sends its history back to the model sends a tool-use turn without its thinking. The model loses its earlier reasoning. Whether a provider also rejects such a request was not tried.

## Suggested fix

Write `getParts()` instead of the text and the tool calls, for example as JSON typed as `List<MessagePart>`, and rebuild the message with `AssistantMessage.builder().parts(…)`.

## Workaround in use

`LoopState.serializer()` in `agents/regulation` replaces the serializer of `AssistantMessage` with `WholeAssistantMessageSerializer`, which does that. Rejected: switching the copying off with `disableCloneState()`, because a saved state would still lose the parts. Covered by `LoopStateTest` and `SameRequestsBusinessTest`.

## Not covered

The module's JSON-based serializers and streaming were not looked at. Media in user messages were not tried.
