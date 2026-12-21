# Inside platform-core

For someone who changes the platform. One level up: [Structure](README.md). How these parts work together: [Tool loop](../operational/tool-loop.md) and [Workflow](../operational/workflow.md).

```mermaid
flowchart TB
  classDef module fill:#bfdbfe,stroke:#1e3a8a,color:#111
  classDef pkg fill:#ccfbf1,stroke:#115e59,color:#111
  classDef external fill:#d1d5db,stroke:#374151,stroke-dasharray:4,color:#111
  AG["Agent<br/>[Module]"]:::module
  subgraph CORE["platform-core [Module]"]
    ANSWER["answer<br/>[Package]<br/>Typed final answer, repair"]:::pkg
    STAGE["stage<br/>[Package]<br/>Typed stage output, repair"]:::pkg
    PROMPT["prompt<br/>[Package]<br/>Prompt files by version"]:::pkg
    ADV["advisor<br/>[Package]<br/>Gates around a model call"]:::pkg
    TOOL["tool<br/>[Package]<br/>Tool list, tool errors"]:::pkg
    GUARD["guard<br/>[Package]<br/>Checks and fences text"]:::pkg
    RUN["run<br/>[Package: no Spring]<br/>Budget, stop rules, cost"]:::pkg
    MODEL["model<br/>[Package]<br/>Settings, retries, errors"]:::pkg
    AUDIT["audit<br/>[Package]<br/>Guard decisions, stops"]:::pkg
    MASK["masking<br/>[Package]<br/>Finds and hides personal data"]:::pkg
    TEL["telemetry<br/>[Package]<br/>Spans, metrics, payloads"]:::pkg
  end
  LLM["Model provider<br/>[External system]"]:::external
  OBS["Grafana LGTM<br/>[External system]"]:::external
  AG -- "Final answer to check" --> ANSWER
  AG -- "Stage messages" --> STAGE
  PROMPT -- "Prompt text, version" --> AG
  AG -- "Tools" --> TOOL
  AG -- "Prompt, run" --> ADV
  STAGE -- "Stage call" --> ADV
  ADV -- "Text to check" --> GUARD
  ADV -- "Steps, tokens" --> RUN
  MODEL -- "Retry policy, breaker" --> ADV
  ADV -- "Model call" --> LLM
  GUARD -- "Decision" --> AUDIT
  MASK -- "Personal data rules" --> GUARD
  MASK -- "Masked text" --> TEL
  RUN -- "Outcome, usage, cost" --> TEL
  TEL -- "Spans, metrics, logs" --> OBS
```

| Drawn as | Means |
| --- | --- |
| Green-blue | Java package |
| Blue | Gradle module |
| Grey, dashed | External system |
| Arrow | Data moves this way |

| Package | Main classes | What it is for |
| --- | --- | --- |
| `run` | `RunContext`, `RunBudget`, `StopRules`, `RunOutcome`, `ModelPrices` | The state of one run. It has no Spring in it, so an agent's domain may use it |
| `advisor` | `GuardAdvisor`, `RunBudgetAdvisor`, `RunCostAdvisor`, `ModelFallbackAdvisor` | The gates that every model call passes |
| `answer` | `FinalAnswerCallback`, `RunAnswer`, `RepairingToolCallingManager`, `FinishNoticeAdvisor` | A tool loop's typed answer |
| `stage` | `StageCaller`, `StageOutput`, `StageReply` | A workflow's typed stage output |
| `guard` | `Guardrails`, `InjectionMarkerGuard`, `PiiGuard`, `Fence` | Checks that fail closed, and tags around untrusted text |
| `tool` | `AgentTools`, `ToolErrorProcessor`, `UnknownToolResolver` | A tool list in a fixed order, and errors a model can act on |
| `model` | `AgentModelProperties`, `ModelErrors`, `model-defaults.yml` | Which models, their prices, and which errors are worth another try |
| `prompt` | `PromptRegistry`, `VersionedPrompt` | Loads `prompts/<id>/<version>.md` |
| `telemetry` | `RunTelemetry`, `PayloadRecorder`, `MeteredToolCallingManager` | One span and one summary line per run, and the payloads beside it |
| `masking` | `PiiDetector`, `PiiMasker` | One set of rules for finding personal data, used by guards and telemetry |
| `audit` | `AuditLog`, `AuditEvent` | Every guard decision and early stop, without the checked text |

**Follow one question.** The agent loads its prompt from `prompt` and starts a run in `run`. Each call goes through `advisor`, which asks `guard` about the text and `run` about the budget. The reply comes back the same way. `telemetry` writes down what happened, after `masking` has hidden personal data.

The screening model's advisor is in `advisor` too. It is left out of the drawing because no agent uses it.
