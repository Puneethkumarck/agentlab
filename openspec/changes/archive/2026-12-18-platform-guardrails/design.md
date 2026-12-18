## Context

`Guardrails`, the two guards and `GuardAdvisor` already live in `platform-core`; only their wiring is in research. `AuditLog` is a bean of `AgentTelemetryAutoConfiguration`.

## Decisions

- **One auto-configuration in `platform.guard`, after `AgentTelemetryAutoConfiguration`,** so the `AuditLog` it needs exists. Each bean is `@ConditionalOnMissingBean`, so an agent can replace one guard, the whole `Guardrails`, or the advisor.
- **Extra guards are appended at both stages.** `Guardrails` takes `ObjectProvider<Guard>` and adds every `Guard` bean other than the two defaults after them, in bean order, at input and at output. Injection and PII stay first, because they are the AG-G checks every agent must keep; a guard that should run in another order or at one stage only means the agent declares its own `Guardrails`.
- **The timeout is a one-field properties record with its default in the record.** `agentlab.guard` has no nested record, so the partial-binding trap of #48 does not apply, and a defaults file would only repeat the value. The positivity check and its message move with it (`agentlab.guard.timeout must be positive`).

## Risks / Trade-offs

- An agent that registers a `Guard` bean meant only for one stage gets it at both. The default is the safer side (more checks), and replacing `Guardrails` is one bean.
