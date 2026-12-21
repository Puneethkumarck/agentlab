# A workflow

Code decides what comes next, and the model only fills in one stage at a time. The news desk works this way. Its one variant so far, `baseline`, has a single stage. This page follows one digest.

```mermaid
flowchart TB
  classDef step fill:#ccfbf1,stroke:#115e59,color:#111
  classDef choice fill:#fde68a,stroke:#92400e,color:#111
  classDef ext fill:#d1d5db,stroke:#374151,stroke-dasharray:4,color:#111
  subgraph ENGINE["Agent's workflow"]
    S([News day]) --> A1["Start run and span,<br/>build the stage's messages"]:::step
    A9["Name the outcome,<br/>finish the span"]:::step --> E([Digest])
  end
  subgraph STAGE["StageCaller [Package: stage]"]
    B1["Ask for output<br/>in the stage's schema"]:::step
    B2{"Stopped, or valid<br/>by schema and rules?"}:::choice
    B2 -- "Invalid, first time" --> B3["Add the problems found"]:::step
    B3 -- "Repair request" --> B1
  end
  subgraph ADV["Gates around each model call [Package: advisor]"]
    C1["Budget: reserve a step"]:::step --> C2["Call with retries,<br/>then the fallback model"]:::step
    C3["Count tokens, stop rules,<br/>guard the reply"]:::step
  end
  subgraph LLM["Model provider [External system]"]
    D1["Write the stage's output"]:::ext
  end
  A1 -- "Messages, schema, rules" --> B1
  B1 -- "Stage call" --> C1
  C2 -- "Guarded request" --> D1
  D1 -- "Reply, token counts" --> C3
  C3 -- "Reply, or empty when stopped" --> B2
  B2 -- "Valid, stopped, or invalid twice" --> A9
```

| Drawn as | Means |
| --- | --- |
| Frame | The part that does the work |
| Rectangle | Step |
| Diamond | Decision, made by code |
| Grey, dashed | Outside this repository |
| Arrow | What happens next, with the data it carries |

## The story

1. **The agent starts the run as a workflow** (`RunContext.startWorkflow`). It has no goal tool, so the run cannot stagnate.
2. **`StageCaller` asks for one stage's output** with a JSON schema. It offers no tools, and refuses options that name some.
3. **The gates are the same** as in a [tool loop](tool-loop.md): guard, budget and fallback, in that order. The input guard does not run here, because `StageCaller` passes it no input: a digest request holds a date, not a question. The text of the feeds is fenced as untrusted, and the output guard checks the reply.
4. **Code reads the reply** into a record and checks the stage's own rules. For the news desk these are rules about the digest and the feed items it cites.
5. **An invalid reply gets one repair**, with the problems listed. When the first reply was cut off by the output limit, the repair may be up to twice as long.
6. **The result is one of three:** valid, invalid with its problems, or stopped with the run's outcome. The workflow has to handle all three, because the type is sealed.

## Planned

- **Five more variants** of the news desk, with more stages and with calls in parallel.
- **Checkpoints**, so that a long run can go on where it stopped ([ADR-0004](../../adr/0004-checkpoints-in-postgres-behind-a-platform-port.md), #98). Until then a run that ends early starts over.
