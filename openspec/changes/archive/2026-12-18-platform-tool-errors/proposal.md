## Why

The tool-error contract the model reads (`{"error":{"code","message","fix"}}`, codes 101–199) is platform behaviour: `MeteredToolCallingManager` in `platform-core` already counts a tool result as an error by its `AGL-<PREFIX>-NNNN` code. Its code, though, lives in research's `infrastructure/engine`, and the unknown-tool reply names a hard-coded list of tools. Every later agent would copy it (#49, parent #1).

## What Changes

- `platform-core` gains `com.agentlab.platform.tool`: `ToolError`, `ToolErrorCodes` (built from an agent prefix: the generic codes 101–107 and `code(n)` for an agent's own), `ToolErrorRule` and `ToolErrorRules`, a `ToolErrorProcessor` that maps a tool's exception through the agent's rules, and an `UnknownToolResolver` that lists the tools the agent registers as `ToolCallbackProvider` or `ToolCallback` beans.
- `ToolErrorAutoConfiguration` wires the processor and the resolver when the agent defines a `ToolErrorCodes` bean, and backs off when the agent defines its own `ToolExecutionExceptionProcessor` or `ToolCallbackResolver`.
- Research keeps only its prefix `RES`, its own code 108 (`ResearchToolErrors`), and its rules (a `ToolErrorRules` bean in `ToolErrorConfiguration`). Its four tools are offered through one `ResearchTools` bean, a `ToolCallbackProvider` that both loops use, so the unknown-tool reply and the request list the same tools.
- Every tool error research sends is byte-for-byte the same.

## Capabilities

### New Capabilities

- `platform-tool-errors`: the tool-error result, its codes, the exception processor and the unknown-tool resolver, as `platform-core` provides them.

### Modified Capabilities

None. Research's "Tool errors are results" requirement is unchanged; only where its code lives moves.

## Impact

- `platform-core`: new package, auto-configuration and unit tests. `spring-ai-model` is already on its classpath.
- `agents/research`: `ToolError`, `ToolErrorCodes`, `ToolErrorProcessor`, `UnknownToolResolver` and their tests leave `infrastructure/engine`; `ResearchTools`, `ResearchToolErrors` and `ToolErrorConfiguration` are added. Both loop adapters take `ResearchTools` instead of four tool fields. Business tests change only the `ToolError` import.
- No property, API, `ERRORS.md` or prompt change.
