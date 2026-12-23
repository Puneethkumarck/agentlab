# Structure: the modules and what an agent plugs in

**Answers:** which parts is the platform made of, and who owns what? **For:** someone who adds an agent or changes the platform. One level up: [The platform and its neighbours](l1-system-context.md).

```mermaid
flowchart TB
  classDef external fill:#d1d5db,stroke:#374151,stroke-dasharray:4,color:#111
  classDef module fill:#bfdbfe,stroke:#1e3a8a,color:#111
  classDef planned fill:#fff,stroke:#6b7280,stroke-dasharray:4,color:#111
  TEST["platform-test<br/>[Module: Java library]<br/>Rules, stubs, recordings"]:::module
  EVAL["platform-eval<br/>[Module: Java library]<br/>Asks, grades, reports"]:::module
  subgraph AG["Agents [Spring Boot services]"]
    RES["Research assistant<br/>[Module: agents/research]<br/>Tool loop, built twice"]:::module
    REPO["Slack agent<br/>[Module: agents/repodesk]<br/>Tool loop"]:::module
    NEWS["News desk<br/>[Module: agents/newsdesk]<br/>Workflow"]:::module
  end
  SLACK["platform-slack<br/>[Module: Java library]<br/>Line to Slack, calls, escaping"]:::module
  CORE["platform-core<br/>[Module: Java library]<br/>Runs a model within limits"]:::module
  CP["Checkpoints<br/>[Planned: ADR-0004]<br/>Resume a long run"]:::planned
  LLM["Model provider<br/>[External system]"]:::external
  OBS["Grafana LGTM<br/>[External system]"]:::external
  TEST -- "Scripted and saved replies" --> AG
  EVAL -- "Eval cases; answers and cost come back" --> AG
  RES -- "Prompt, tools,<br/>answer rules" --> CORE
  REPO -- "Prompt, tools,<br/>answer rules" --> CORE
  NEWS -- "Stage input,<br/>output rules" --> CORE
  REPO -- "Replies" --> SLACK
  SLACK -- "Events" --> REPO
  NEWS -- "Digests" --> SLACK
  SLACK -- "Commands" --> NEWS
  CORE -- "Guarded calls" --> LLM
  CORE -- "Spans, logs, metrics" --> OBS
  CORE -. "State of a run (planned)" .-> CP
```

| Drawn as | Means |
| --- | --- |
| Blue | Gradle module |
| Grey, dashed | External system |
| White, dashed | Planned, not on `main` |
| Solid arrow | Data moves this way, not a code dependency |
| Dotted arrow | Planned flow |

## The four modules

| Module | What it gives | Used when |
| --- | --- | --- |
| `platform-core` | Run limits, guards, model access with retries and fallback, typed answers, prompts, tool errors, cost and telemetry ([inside](l3-platform-core.md)) | In production |
| `platform-slack` | A connection to Slack that renews itself, calls with their retries, and escaped text. The agent brings a `SlackListener` that decides what an event means | In production, by agents in Slack |
| `platform-test` | ArchUnit and test-shape rules, stubs and recordings of model replies, one shared WireMock and Postgres | In tests |
| `platform-eval` | Eval cases from YAML, graders, a pass-rate gate, a cost cap, result tables, and a judge for "is this backed by its sources?" | In paid evals |

## What an agent plugs in

Most of the platform switches itself on. `platform-core` holds four Spring Boot auto-configurations: model access, telemetry, tool errors and guardrails.

| The agent gives | Needed | It gets |
| --- | --- | --- |
| `spring.application.name` | Always, or it does not start | Every metric and log tagged with its name |
| `agentlab.model` with `ids`, `fallback-ids` and `prices` | Always | Retries, circuit breaker, fallback model, cost per run |
| The actuator, OpenTelemetry and one Spring AI model starter | Always | Traces, metrics and access to the provider |
| A `RunBudget`: steps, tokens, time | For each run | A run that always ends |
| Prompt files with versions | For each prompt | The versions recorded with each run |
| A `ToolErrorCodes` bean, `ToolErrorRules`, and tool resolution fallback switched on | With tools | Tool errors that tell the model what to do next |
| Its answer type and the rules for it | In a tool loop | `final_answer`, with one repair |
| A schema and rules for each stage | In a workflow | Checked stage output, with one repair |
| A `Guard` bean | If it wants more | Its own check after the injection and personal data guards |

## Which agent uses what

| Part of `platform-core` | Research assistant | News desk | Slack agent |
| --- | --- | --- | --- |
| Budget, guards, fallback, telemetry, prompts | ✓ | ✓ | ✓ |
| Tools and typed final answer | ✓ | | ✓ |
| Stages (`StageCaller`) | | ✓ | |
| Finish notice, spending per call | | | ✓ |
| A guard of its own | | | ✓ |
| Screening model (`agentlab.model.screening`) | | | |

**No agent uses the screening model today.** It was built for the Slack agent (#148), which then chose Jev instead.

## Where to find it

| Element | Read from |
| --- | --- |
| The modules and their dependencies | `settings.gradle`, each `build.gradle` |
| The auto-configurations | `platform-core/src/main/resources/META-INF/spring` |
| What each agent uses | The imports of `com.agentlab.platform` in each agent's `src/main` |
| Checkpoints | [ADR-0004](../../adr/0004-checkpoints-in-postgres-behind-a-platform-port.md) and issue #98, both without code so far |

## Open questions

- These parts are not traced to user processes, because this model has no functional view.
- Should the screening model stay in the platform while no agent uses it? [ADR-0006 of the Slack agent](../../../agents/repodesk/docs/adr/0006-messages-are-screened-by-jev-without-a-fallback.md) keeps it as the second choice after Jev.
