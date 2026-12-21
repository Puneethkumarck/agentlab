# A tool loop

The model decides what to look up, and when it is done. The Slack agent and the research assistant work this way. This page follows one question to the Slack agent.

```mermaid
flowchart TB
  classDef step fill:#ccfbf1,stroke:#115e59,color:#111
  classDef choice fill:#fde68a,stroke:#92400e,color:#111
  classDef ext fill:#d1d5db,stroke:#374151,stroke-dasharray:4,color:#111
  subgraph ENGINE["Agent's engine"]
    S([Question]) --> A1["Start run and span"]:::step
    A9["Name the outcome,<br/>finish the span"]:::step --> E([Reply])
  end
  subgraph ADV["Gates around each model call [Packages: advisor, answer]"]
    B1["Add a reminder or<br/>finish notice if due"]:::step --> B2{"Guard: question<br/>allowed? (first call)"}:::choice
    B2 -- "Yes" --> B3{"Budget: a step left?"}:::choice
    B3 -- "Yes" --> B4["Call with retries,<br/>then the fallback model"]:::step
    B5["Record tokens and cost"]:::step --> B6{"Budget, refusal,<br/>same calls again?"}:::choice
    B6 -- "Go on" --> B7{"Guard: reply allowed?"}:::choice
    B7 -- "Yes" --> B8{"Tool calls<br/>in the reply?"}:::choice
  end
  subgraph LLM["Model provider [External system]"]
    C1["Write a reply"]:::ext
  end
  subgraph TOOLS["Tool calls [Packages: tool, answer, guard, telemetry]"]
    D1["Run the tools"]:::step --> D2{"final_answer?"}:::choice
    D2 -- "No, or needs its repair" --> D3["Fence and count the results"]:::step
  end
  A1 -- "Prompt, tools, run" --> B1
  B4 -- "Guarded request" --> C1
  C1 -- "Reply, token counts" --> B5
  B8 -- "Yes" --> D1
  D3 -- "Longer conversation" --> B1
  B8 -- "No: remind, once" --> B1
  D2 -- "Valid, or no repair left" --> A9
  B2 -- "No" --> A9
  B3 -- "No" --> A9
  B6 -- "Stop" --> A9
  B7 -- "No" --> A9
  B8 -- "No, and the repair is used up" --> A9
```

| Drawn as | Means |
| --- | --- |
| Frame | The part that does the work |
| Rectangle | Step |
| Diamond | Decision, made by code |
| Grey, dashed | Outside this repository |
| Arrow | What happens next, with the data it carries |

## The story

1. **The agent starts a run** with a budget and opens a span. The run travels with every call, inside Spring AI's tool context, so each gate finds it.
2. **The gates run in a fixed order**, from the outside in:

   | Order | Advisor | On the way in | On the way back |
   | --- | --- | --- | --- |
   | +1 | `FinalAnswerReminderAdvisor` | | Reminds a model that stopped without a final answer. This uses up the one repair |
   | +3 | `FinishNoticeAdvisor` | Tells the model to finish when the budget is nearly used | |
   | +5 | `GuardAdvisor` | Checks the question, before the first step | Checks the reply's text and final answer |
   | +10 | `RunBudgetAdvisor` | Reserves a step, or stops the run | Counts tokens, applies the stop rules |
   | +15 | `RunCostAdvisor` | | Reports what the call cost |
   | +20 | `ModelFallbackAdvisor` | Retries, then switches to the fallback model | Records the call |

   Only the Slack agent uses +3 and +15. The numbers count from Spring AI's `ToolCallingAdvisor`, which runs the loop.
3. **A stop is quiet.** A gate that says no returns an empty reply, which ends the loop. The run already knows why.
4. **Tools run, and their results come back wrapped.** Results are fenced as untrusted text, so that the model can tell them from instructions. The wrappers around Spring AI's tool manager, from the inside out, are repair, fence and count. An agent adds the repair itself, as a `ToolCallingManagerDecorator` bean.
5. **`final_answer` ends the loop when code accepts it.** Otherwise the model sees what is wrong and gets one more try. That try is a step like any other.
6. **Once a run has switched to the fallback model, it stays there.**

## Watching it

Each run is one trace, with a span for each gate, model call and tool call. The full text is in log records beside it, with personal data masked ([ADR-0002](../../adr/0002-large-run-payloads-as-log-records.md)). The [root README](../../../README.md#follow-one-red-number) shows one.

## The same loop by hand

The research assistant also has `HandWrittenLoopResearchAdapter`: the same gates, called one after another in a `while` loop. Read it beside this page to see what the framework does for you. The business tests run on both.
