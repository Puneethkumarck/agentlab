# Spring AI 2.1: `ToolCallback.call(String, ToolContext)` logs the tool's name at info, also when the model made it up

## Summary

The default `ToolCallback.call(String toolInput, ToolContext context)` writes an info line with the tool's name before it calls the tool. For a registered tool that is harmless. For a callback that a `ToolCallbackResolver` builds for a name the application does not know, the name is text the model wrote, so text from a user or from a page the model read can reach the application's log.

## Versions

| Component | Version |
| --- | --- |
| Spring AI (`spring-ai-model`) | 2.1.1 |
| Spring Boot | 4.2.1 |
| Java | 25 |
| Call path | blocking tool loop |

## What the input is

A model reply that asks for a tool that is not registered, with any text as its name.

## What the library does with it

Read from the 2.1.1 bytecode: when the context is not empty and info is enabled, `org.springframework.ai.tool.ToolCallback.call(String, ToolContext)` logs `getToolDefinition().name()` through its own static logger, then calls `call(toolInput)`.

| | Expected | Actual |
| --- | --- | --- |
| Tool name written by the model | not in the log, or at debug | in the log at info |

## How to reproduce

Register a `ToolCallbackResolver` that returns a callback for every name and implements only `call(String)`. Script a reply that asks for the tool `my secret text`, with a tool context set. The log holds the name.

## Impact

An application that keeps people's text out of its log cannot rely on its own log statements alone.

## Suggested fix

Log at debug, or leave the name out.

## Workaround in use

`UnknownToolResolver` in `platform-core` overrides `call(String, ToolContext)` in the callback it builds, and its own line names only the error code. Rejected: switching the logger off, since each agent would have to remember it. Covered by `UnknownToolResolverTest`.

## Not covered

Other places in Spring AI that may log a tool's name were not searched. Streaming was not tried.
