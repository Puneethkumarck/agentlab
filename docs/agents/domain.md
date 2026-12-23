# Domain Docs

How the engineering skills should consume this repo's domain documentation when exploring the codebase.

## Layout: multi-context

AgentLab is one Gradle monorepo with one module per agent. Each agent has its own domain words, so each gets its own context; the shared platform libraries form one more.

```
/
├── CONTEXT-MAP.md                     ← lists every context below
├── docs/adr/                          ← system-wide decisions (platform, build, model policy)
├── platform-core/ platform-test/ platform-eval/ platform-slack/
│   └── CONTEXT.md                     ← one shared "platform" context, at platform-core/CONTEXT.md
└── agents/
    ├── research/
    │   ├── CONTEXT.md
    │   └── docs/adr/                  ← decisions for this agent only
    └── <agent>/
        ├── CONTEXT.md
        └── docs/adr/
```

## Before exploring, read these

- **`CONTEXT-MAP.md`** at the repo root: it points at each context's `CONTEXT.md`. Read the ones relevant to the topic: the agent you are working on, and `platform-core/CONTEXT.md` when the work touches a platform library.
- **`docs/adr/`**: system-wide ADRs that touch the area you're about to work in.
- **`agents/<agent>/docs/adr/`**: decisions for that agent only.

If any of these files don't exist, **proceed silently**. Don't flag their absence; don't suggest creating them upfront. The `/domain-modeling` skill (reached via `/grill-with-docs` and `/improve-codebase-architecture`) creates them lazily when terms or decisions actually get resolved, and adds each new context to `CONTEXT-MAP.md`.

A term two agents share with different meanings stays in each agent's own `CONTEXT.md`. A term every agent means the same way (run, budget, tool call, eval case) belongs in the platform context.

## Use the glossary's vocabulary

When your output names a domain concept (in an issue title, a refactor proposal, a hypothesis, a test name), use the term as defined in `CONTEXT.md`. Don't drift to synonyms the glossary explicitly avoids.

If the concept you need isn't in the glossary yet, that's a signal: either you're inventing language the project doesn't use (reconsider) or there's a real gap (note it for `/domain-modeling`).

## Flag ADR conflicts

If your output contradicts an existing ADR, surface it explicitly rather than silently overriding:

> _Contradicts ADR-0007 (event-sourced orders), but worth reopening because…_
