# Design

## Context

See proposal.md for the motivation. Today research wires these up itself:

- `TelemetryConfiguration`: `RunTelemetry` and `PayloadRecorder`.
- `GuardrailsConfiguration`: `MeteredAuditLog`, `MaskingObservationFilter` and `MaskingMeterFilter`, beside the guards.
- `ToolCallingConfiguration`: a `BeanPostProcessor` that builds `Metered(Fencing(Repairing(manager)))`.
- `application.yml`: the `management.*` observability block and the `spring.ai.*observations` switches.

The #12 learning holds here: metering must wrap every other decorator, or a rejected `final_answer` counts as a success.

Boot 4.2 facts, checked in its jars and reference docs:

- `EnvironmentPostProcessor` is `org.springframework.boot.EnvironmentPostProcessor`, registered in `META-INF/spring.factories`.
- A file pulled in by `spring.config.import` takes precedence over the file that imports it.
- The auto-configurations to order after are `OpenTelemetrySdkAutoConfiguration`, `ObservationAutoConfiguration`, `MetricsAutoConfiguration` and `CompositeMeterRegistryAutoConfiguration`. The last one defines the `MeterRegistry` bean; the export auto-configurations come before it.
- `SpringApplication` moves `defaultProperties` to the end after the post-processors run, so those stay below the platform defaults. No agent sets a platform setting that way. The eval launcher's `management.otlp.metrics.export.enabled=false` lost to research's own yml before this change too.

## Goals / Non-Goals

**Goals:**

- An agent gets the platform's observability by depending on `platform-core` and setting `spring.application.name`.
- Each bean backs off when an agent defines its own.
- Research behaves exactly as before: same metrics, spans, log records and tags.

**Non-Goals:**

- Masking in logback stays an include in each agent's `logback-spring.xml`, because logback config cannot come from a library cleanly.
- Model prices stay in each agent.
- The guard list and the `Guardrails` bean stay in research. Which guards run is an agent choice.
- No ADR or standard is edited.

## Decisions

### Defaults through an `EnvironmentPostProcessor`, not `spring.config.import`

`platform-core` ships `com/agentlab/platform/telemetry/telemetry-defaults.yml`. A `TelemetryDefaultsEnvironmentPostProcessor` adds it as the last (lowest-precedence) property source.

The issue proposed a one-line `spring.config.import` in each agent. Two facts rule it out:

- An imported file overrides the agent's own `application.yml`, so these would not be defaults the agent could override.
- An agent that forgets the line silently drops to sampling 0.1 and loses its `agent` tag.

The post-processor cannot be forgotten, and it keeps the agent's yml in charge.

Cost: the settings are not visible in the agent's yml. The defaults file carries comments, and research's configuration test checks the resolved values.

This departs from the base standard's "one `application.yml` holds every setting", which AG-H4 (cross-cutting behaviour lives in the platform) outranks. Step 5 decides whether the departure needs an ADR, filed as a separate `ready-for-human` issue.

The defaults file holds:

- `management.tracing.sampling.probability: 1.0`
- the OTLP export switches for traces, logs and metrics, plus their endpoints
- `management.metrics.tags.agent: ${spring.application.name}`
- the five content-capture switches, all `false`

### Agent name from `spring.application.name`

The auto-configuration reads the name from the `Environment`. When it is missing or blank, it fails with an `IllegalStateException` naming the property, so there is no constant to keep in step and no silent `application` tag.

The meter tag uses the same property through a placeholder. Without a name, that placeholder fails to resolve too, which is consistent.

### One auto-configuration: `AgentTelemetryAutoConfiguration`

It lives in `com.agentlab.platform.telemetry` and is listed in `META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports`. It uses `@AutoConfiguration(afterName = {...})` with the four Boot classes, so it never depends on Boot module classes at compile time.

| Bean | Condition | Notes |
| --- | --- | --- |
| `RunTelemetry` | `@ConditionalOnMissingBean`, `@ConditionalOnBean(ModelPrices)` | Prices belong to the agent |
| `PayloadRecorder` | `@ConditionalOnMissingBean`, `@ConditionalOnBean(OpenTelemetry)` | |
| `AuditLog` | `@ConditionalOnMissingBean` | `MeteredAuditLog(Slf4jAuditLog, name, meters)`; a missing `MeterRegistry` fails startup rather than silently dropping the bean |
| `MaskingObservationFilter`, `MaskingMeterFilter` | `@ConditionalOnMissingBean` | |
| Tool-calling `BeanPostProcessor` | static `@Bean` | Next section |

### The tool-calling chain is built in one place, with an extension point

`platform-core` adds the interface `ToolCallingManagerDecorator`, with one method: `ToolCallingManager decorate(ToolCallingManager)`.

The platform's `BeanPostProcessor` wraps each `ToolCallingManager` that is not already a `MeteredToolCallingManager` as follows:

1. It applies the agent's decorator beans in `@Order` order, innermost first.
2. It wraps the result in `FencingToolCallingManager`.
3. It wraps that in `MeteredToolCallingManager`.

Research's `ToolCallingConfiguration` shrinks to one `ToolCallingManagerDecorator` bean that adds `RepairingToolCallingManager`.

Alternatives considered:

- **Two `BeanPostProcessor`s, one in the platform and one in the agent.** Their order decides the nesting, which is the failure mode #12 found.
- **The platform meters only and the agent keeps fencing.** Fencing is a guard every agent needs (AG-G), so it belongs in the platform anyway.

### Tests

The `platform-core` integration suite gets a minimal `@SpringBootApplication` (`TelemetryTestApplication`) with:

- `spring.application.name: test-agent`
- a `ModelPrices` bean
- the actuator and OpenTelemetry starters every agent carries, which `platform-core` itself declares only for tests
- test-scoped actuator, OpenTelemetry starter, OTLP log and span exporters, and the OTLP meter registry

| Test | Kind | What it checks |
| --- | --- | --- |
| `TelemetryExportIntegrationTest` | integration, moved | Export off |
| `TelemetryExportEnabledIntegrationTest` | integration, moved | Export on |
| `AgentTelemetryAutoConfigurationIntegrationTest` | integration | Defaults, the `agent` tag, one of each bean, back-off of every bean, `@Order` of decorator beans |
| `AgentTelemetryStartupIntegrationTest` | integration | Agent override of a setting, app-name failure |
| `ToolCallingChainPostProcessorTest` | unit | Chain nesting, with a rejecting decorator counted as an error |
| `TelemetryDefaultsEnvironmentPostProcessorTest` | unit | Source order and all five content-capture switches, in the fast gate |

`ObservationContentConfigurationTest` in research becomes `ObservabilityIntegrationTest`. With export on, it checks the OTLP exporters, the `agent=research` tag on the exported registry, sampling, and the content switches in the resolved `Environment`. `RunObservabilityBusinessTest` stays unchanged and is the end-to-end proof for research.

## Risks / Trade-offs

- [The settings are hidden from the agent's yml] → Comments in `telemetry-defaults.yml`, the research configuration test, and a line in `platform-core/CONTEXT.md` or the module description.
- [A bean name clash between the agent and the platform when the types differ] → Each bean has a distinct name, and all are conditioned on a missing bean of that type.
- [The research image fails to start because of an auto-configuration condition] → Start the built image once in the local stack (the #13 learning).
