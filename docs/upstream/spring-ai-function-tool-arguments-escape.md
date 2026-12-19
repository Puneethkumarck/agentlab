# Spring AI 2.1: arguments that FunctionToolCallback cannot convert fail the whole tool loop

## Summary

When a model calls a tool built with `FunctionToolCallback` and its arguments do not fit the input type, the conversion error leaves the tool-calling loop as an `IllegalStateException`. The `ToolExecutionExceptionProcessor` is never asked, so the model does not see the error and cannot correct itself. The same mistake on a `@Tool` method is reported to the model.

## Versions

| Component | Version |
| --- | --- |
| Spring AI (`spring-ai-model`, `spring-ai-client-chat`) | 2.1.1 |
| Spring Boot | 4.2.1 |
| Java | 25 |
| Call path | blocking, `ChatClient` with `ToolCallingAdvisor`, and `ToolCallingManager` called directly |

## What the input is

A tool call whose arguments are valid JSON of the wrong shape, such as `{"citations":"none"}` for a record whose `citations` is a `List<Integer>`.

## What the library does with it

Read from the 2.1.1 bytecode and seen in a stack trace. `FunctionToolCallback.call(String, ToolContext)` calls `JsonHelper.fromJson(...)` and then `callMethod(...)`. Only `callMethod` wraps exceptions in `ToolExecutionException`. `DefaultToolCallingManager.executeToolCall` catches only `ToolExecutionException`.

| | Expected | Actual |
| --- | --- | --- |
| `FunctionToolCallback`, arguments of the wrong shape | `ToolExecutionException`, processed into a tool result | `IllegalStateException: Conversion from JSON to … failed` leaves `ChatClient.call()` |
| `@Tool` method, argument of the wrong type | the same | as expected: the loop goes on |

## How to reproduce

Register `FunctionToolCallback.builder("answer", (Args a) -> "ok").inputType(Args.class)` with `record Args(List<Integer> citations) {}`, let a stub `ChatModel` reply with a call to `answer` with `{"citations":"none"}`, and call the `ChatClient`.

## Impact

One malformed tool call ends the request with an exception, where a tool loop would normally recover in its next turn.

## Suggested fix

Move the conversion in `FunctionToolCallback.call` inside the block that wraps exceptions in `ToolExecutionException`.

## Workaround in use

`platform-core`'s `FinalAnswerCallback` wraps the `FunctionToolCallback`, catches the `IllegalStateException` and rethrows it as a `ToolExecutionException`. A recorder that fails is already wrapped by the library, so the catch does not hide it. Declaring the tool as a `@Tool` method was rejected, because the platform builds the tool for an arguments type each agent supplies. `FinalAnswerFlowTest` and both research loop adapter tests cover it.

## Not covered

The streaming call path was not checked. Our own unit test had mocked the `ToolCallingManager`, which is why the failure went unseen here until a test ran the real one.
