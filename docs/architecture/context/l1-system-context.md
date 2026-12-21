# The platform and its neighbours

For anyone who wants the platform in one picture. One level deeper: [Structure](README.md).

```mermaid
flowchart LR
  classDef person fill:#e5e7eb,stroke:#374151,color:#111
  classDef external fill:#d1d5db,stroke:#374151,stroke-dasharray:4,color:#111
  classDef module fill:#bfdbfe,stroke:#1e3a8a,color:#111
  DEV(["Agent developer<br/>[Person]<br/>Builds and checks agents"]):::person
  AG["Agents<br/>[Modules: Spring Boot]<br/>Research assistant, news desk,<br/>Slack agent"]:::module
  PL["Platform<br/>[Modules: Java libraries]<br/>Limits, guards, model access,<br/>telemetry, test and eval support"]:::module
  LLM["Model provider<br/>[External system]<br/>Claude by default"]:::external
  OBS["Grafana LGTM<br/>[External system]<br/>Traces, logs, metrics"]:::external
  DEV -- "Prompts, tools, rules, eval cases" --> AG
  AG -- "Request, prompt, tools, budget" --> PL
  PL -- "Checked answer or run outcome" --> AG
  PL -- "Guarded model calls" --> LLM
  LLM -- "Replies, token counts" --> PL
  PL -- "Spans, masked payloads, cost" --> OBS
  OBS -- "What a run did and cost" --> DEV
```

| Drawn as | Means |
| --- | --- |
| Grey, rounded | Person |
| Blue | Modules in this repository |
| Grey, dashed | External system |
| Arrow | Data moves this way |

**The platform is a library, not a service.** It runs inside each agent's process, so there is nothing to start or call over the network. The agent owns the question, the prompts, the tools and the rules of its answer. The platform makes sure that a run stays inside its limits and leaves a trace.

The provider is Claude for every agent. The research assistant can also run on Ollama or an OpenAI-compatible API (`CHAT_MODEL`). The Slack agent's screening calls TypeSafe's Jev from its own adapter, outside the platform's advisors ([its ADR-0006](../../../agents/repodesk/docs/adr/0006-messages-are-screened-by-jev-without-a-fallback.md)).
