# One run, step by step

**Answers:** how do the parts work together while an agent answers? **For:** someone who wants to understand or debug a run.

Every run starts and ends the same way. What differs is who decides what happens next.

```mermaid
flowchart LR
  classDef step fill:#ccfbf1,stroke:#115e59,color:#111
  classDef choice fill:#fde68a,stroke:#92400e,color:#111
  S([Request]) --> A["Start a run<br/>with a budget and a span"]:::step
  A --> Q{"Who decides<br/>what is next?"}:::choice
  Q -- "The model" --> T["Tool loop<br/>Research assistant, Slack agent"]:::step
  Q -- "Code" --> W["Workflow<br/>News desk"]:::step
  T -- "Final answer or stop" --> O["Name the outcome"]:::step
  W -- "Stage output or stop" --> O
  O -- "Steps, tokens, cost" --> F["Finish the span,<br/>write one summary line"]:::step
  F --> E([Answer or outcome])
```

| Drawn as | Means |
| --- | --- |
| Rounded | Start and end |
| Rectangle | Step |
| Diamond | Decision |

| | [Tool loop](tool-loop.md) | [Workflow](workflow.md) |
| --- | --- | --- |
| Who picks the next step | The model | Code |
| Goal is met when | The model calls `final_answer` and code accepts it | The last stage's output passes its checks |
| Tools | Yes | No |
| Input guard | Checks the question | Does not run: `StageCaller` passes no input to it |
| Can end as `STAGNATED` | Yes, on the same tool calls twice in a row | No, it calls no tools ([ADR-0003](../../adr/0003-workflow-runs-meet-their-goal-at-a-final-state.md)) |

## How a run can end

| Outcome | Why |
| --- | --- |
| `ANSWERED` | A checked answer |
| `NOT_FOUND` | The sources do not hold it, and the agent says so |
| `INVALID_ANSWER` | Still broken after one repair |
| `STEP_LIMIT`, `BUDGET_EXHAUSTED`, `TIMEOUT` | A limit of the budget was reached |
| `STAGNATED` | The model asked for the same tool calls twice in a row |
| `GUARD_TRIPPED` | A guard refused, failed or took too long |
| `MODEL_REFUSED` | The model declined |

A model that stays down, fallback included, is not an outcome. It is an error (`ModelUnavailableException`), and the span is marked as failed.

## Where each step lives

The parts are those of [Inside platform-core](../context/l3-platform-core.md).

| Step | Part | Code |
| --- | --- | --- |
| Start a run | `run`, `telemetry` | `RunContext.start`, `RunContext.startWorkflow`, `RunTelemetry.start` |
| Tool loop | Agent, `advisor`, `answer`, `tool` | `FrameworkLoopResearchAdapter`, `HandWrittenLoopResearchAdapter`, `ToolLoopAnswerAdapter`, `ToolLoop` |
| Workflow | Agent, `stage`, `advisor` | `WorkflowDigestAdapter`, `BaselineWorkflow`, `OneSearch` |
| Fence and count tool results | `guard`, `telemetry` | `FencingToolCallingManager`, `MeteredToolCallingManager` |
| Stop rules | `run` | `StopRules` |
| Finish | `telemetry` | `RunSpan.finish` |

## Open questions

- The steps are not traced to user processes, because this model has no functional view.
