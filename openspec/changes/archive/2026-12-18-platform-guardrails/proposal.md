## Why

Research's `GuardrailsConfiguration` builds the guard set every agent needs (AG-G): the injection-marker and PII guards, `Guardrails` with their input and output order, timeout and audit log, and the `GuardAdvisor`. Only the timeout is research's (`research.guard.timeout`). The next agent would copy it, as it would have copied observability (#45), model access (#48) and tool errors (#49) (#51, parent #1).

## What Changes

- `platform-core` gains `AgentGuardrailsAutoConfiguration` and `AgentGuardProperties` (`agentlab.guard.timeout`, default 1 s, positive). It builds `InjectionMarkerGuard`, `PiiGuard`, `Guardrails` and `GuardAdvisor`, each `@ConditionalOnMissingBean`.
- Default order: input checks injection, then PII; output checks PII, then injection. Any other `Guard` bean the agent declares is added after them at both stages, in bean order.
- An agent replaces the whole set by declaring its own `Guardrails` bean.
- Research drops `GuardrailsConfiguration`, `ResearchProperties.Guard` and `research.guard` from its yml; its timeout stays 1 s through the default.

## Capabilities

### New Capabilities

- `platform-guardrails`: the default guard wiring `platform-core` provides.

### Modified Capabilities

- `guardrails`: the timeout property is `agentlab.guard.timeout`.

## Impact

- `platform-core`: two classes, an imports line, unit tests.
- `agents/research`: one configuration class, one properties record and its tests removed; fixtures lose a constructor argument. Guardrails business tests unchanged.
