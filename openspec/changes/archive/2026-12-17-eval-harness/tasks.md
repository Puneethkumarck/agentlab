# Tasks

## 1. Run cost (platform-core)

- [x] 1.1 Add `TokenUsage` and `ModelPrice` with `cost(usage)` to `com.agentlab.platform.run`, test-first in `ModelPriceTest`
- [x] 1.2 Add `research.model.prices` to `ResearchProperties` with the startup check for the pinned and fallback models, test-first in `ResearchPropertiesTest`; set the Opus 5.5, Sonnet 5.5 and Ollama prices in `application.yml` and the fixtures

## 2. Harness (platform-eval)

- [x] 2.1 Add the ArchUnit test for `platform-eval` before production code, as the module rules require
- [x] 2.2 Add `EvalDataset`, `EvalCase` and the YAML loader with validation, test-first in `EvalDatasetsTest`
- [x] 2.3 Add the graders (outcome, schema, citations, facts, known bad, tool path, numbers), test-first in one test class per grader
- [x] 2.4 Add `EvalTarget`, `CaseRun`, `EvalRunner`, `EvalReport` (pass rate, mean cost, p95 latency) and `PassRateGate`, test-first with a fake target
- [x] 2.5 Add `ResultsTable` (write and replace a row), test-first in `ResultsTableTest`

## 3. Research seed set and eval task

- [x] 3.1 Write `agents/research/evals/seed.yaml` (15 cases) and `SeedDatasetTest` checking its coverage, test-first
- [x] 3.2 Add the recording `ChatModel`, the WireMock Wikipedia proxy with the injection fixture and `ResearchEvalTarget` to the test fixtures, test-first in `EvalTargetBusinessTest` (both loops); add the `eval` source set with `ResearchEval` and the `eval` `JavaExec` task (outside both gates, skipped without `ANTHROPIC_API_KEY` with a message); check the skip, and a run against a closed port that fails every case and the gate
- [x] 3.3 Read Spring AI's Anthropic usage mapping and record in `design.md` whether prompt tokens exclude cache tokens; adjust `ModelPrice` use if not
- [x] 3.4 Add an empty `agents/research/evals/results.md` with the table header

## 4. Docs

- [x] 4.1 Update `docs/agents/harness.md` (Evals line), add the eval words to `platform-core/CONTEXT.md`, and write `agents/research/README.md` with the threshold, pass rate, cost and failure modes (AG-R3) and how to run the eval, then run `make fast`
