# Proposal

## Why

Code checks cannot tell whether an answer's claims are supported by the sources it cites. In the first real-model eval (2026-12-17), the injection case's answer added a true fact about King Manuel I that the fetched page did not hold, and it passed every check (AG-E4). Spec #1 now allows one LLM judge, for groundedness (#34). Issue #77 builds it report-only, so the owner can label its verdicts and calibrate it in #34 before it gates (AG-E7).

## What Changes

- An eval dataset may name a judge: the pinned judge model and the version of the judge prompt. Loading fails when the judge model is the dataset's gated model (AG-E6).
- **BREAKING (internal API)**: an agent's eval target reports, for every source of its answer, the source's fields and the tool-result text it was made from, in place of a bare count of sources. The citation check counts these.
- A groundedness judge checks one criterion: every claim in the answer is supported by the sources it cites. It sees only the answer and the cited sources, fenced as data, and returns pass or fail with a one-sentence reason, or a judge error when its reply cannot be read or its call fails (AG-E6).
- The runner judges answered cases after the code checks. A verdict never changes a case's code-check result or the pass-rate gate. The judge's cost counts toward the cost cap and the cost per task.
- The results table gains a groundedness column: answered cases the judge passed, out of those judged.
- Research's eval wires the judge on `claude-sonnet-5-5` (owner's decision, 2026-12-18), writes each case's judge input and verdict next to its transcript as #34's labelling material, and skips the judge when the model provider is not Anthropic.
- The nightly job summary's table header matches the new results table.

## Capabilities

### New Capabilities

- `groundedness-judge`: the judge itself: its one criterion, its input, its verdicts, its pinned model and versioned prompt, and how it treats the text it is given.

### Modified Capabilities

- `eval-harness`: the dataset may name a judge; the runner records each source with its tool-result text, judges answered cases report-only and counts the judge's cost; the results table shows groundedness.
- `research-evals`: research's target pairs each report source with the tool result it came from; the eval task runs the judge and records its verdicts; the nightly summary uses the new header.

## Impact

- `platform-eval`: `CaseRun`, `CaseResult`, `EvalReport`, `EvalRunner`, `EvalDataset`, `EvalDatasets`, `ResultsTable`; a new Spring-free judge port and verdict parsing; a new Spring-aware judge adapter package and its judge prompt resource.
- `platform-core`: `Fence` gains the inverse of `wrap`.
- `agents/research`: `ResearchEvalTarget`, `RecordingChatModel`, `ResearchEval`, `seed.yaml`, `results.md`, README, `.github/workflows/eval.yml`.
- `platform-core/CONTEXT.md` (the eval case is no longer graded by code checks only) and `docs/agents/harness.md`'s Evals line.
- One paid eval run per loop to refresh `results.md` (AG-P3).
