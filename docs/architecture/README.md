# Platform architecture

How `platform-core`, `platform-test`, `platform-eval` and `platform-slack` fit together, and how an agent plugs into them. It is for someone who is learning to build agents, or who adds one here.

**State:** what is on `main` on 2026-12-21. Everything drawn was read from the code; planned parts are marked *planned*. The words are those of the [platform's glossary](../../platform-core/CONTEXT.md).

## Start here

| Question | View | Level of detail | State |
| --- | --- | --- | --- |
| Who uses the platform, and what does it talk to? | [The platform and its neighbours](context/l1-system-context.md) | One box | Current |
| Which modules are there, and what does an agent plug in? | [Structure](context/README.md) | Modules | Current |
| What is inside `platform-core`? | [Inside platform-core](context/l3-platform-core.md) | Packages | Current |
| What happens in one run? | [One run](operational/README.md) | The two shapes of a run | Current |
| What happens at each model call and tool call? | [Tool loop](operational/tool-loop.md) | Step by step | Current |
| How does a run go when code decides the next stage? | [Workflow](operational/workflow.md) | Step by step | Current |
| Who may depend on whom, and which checks run when? | [Code and checks](development/README.md) | Modules and gates | Current |
| How does a change reach `main` and a running agent? | [From a change to a running agent](development/change-to-main.md) | Pipelines | Current |

In a hurry? Read [the tool loop](operational/tool-loop.md). It shows most of what the platform is for.

## Four ideas behind it

1. **Code holds the limits, not the prompt.** A run cannot talk its way past a budget or a guard, because they sit around the model call.
2. **The model's words are checked before anyone sees them.** A final answer and a stage's output are typed, checked by code, and repaired at most once.
3. **The domain knows nothing about Spring AI.** Of the whole platform it may use only the `run` package. An architecture test fails otherwise.
4. **Tests are free, evals are paid.** Tests replay saved or scripted replies. Only evals and recordings call the real model.

## Not covered

- **Inside each agent:** see the READMEs of the [research assistant](../../agents/research/README.md), the [news desk](../../agents/newsdesk/README.md) and the [Slack agent](../../agents/repodesk/README.md).
- **Data and deployment:** the platform has no store of its own yet, and the local stack is in the [root README](../../README.md#quick-start).

The kinds of boxes and arrows in the drawings are in [metamodel.md](metamodel.md). Decisions are in [docs/adr](../adr).
