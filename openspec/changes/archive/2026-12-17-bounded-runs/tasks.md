# Tasks

## 1. Run package (platform-core)

- [x] 1.1 `RunBudget` tests first (defaults, non-positive limits rejected), then the record with `defaults()`
- [x] 1.2 `RunOutcome` gains `STEP_LIMIT`, `BUDGET_EXHAUSTED`, `TIMEOUT`, `STAGNATED`; update `RunOutcomeTest`
- [x] 1.3 `ToolCallRequest`, `Step` and `StopRules` tests first (each rule, the order before a call and after a reply, answer on the last step, budget before goal, goal before stagnation, stagnation by set, empty set never stagnates), then the types
- [x] 1.4 `RunContext` tests first with a stepping time source (steps and tokens summed, stop outcome recorded once and kept, previous step tracked), then the class

## 2. Budget advisor (platform-core)

- [x] 2.1 `RunBudgetAdvisor` tests first in a scripted chain through the production `ToolCallingAdvisor` loop (step cap refuses the next call; budget stops after a reply and its tool does not run; stagnation with reordered JSON arguments; goal tool not stopped; request without a run context passes through; reply without usage counts zero), then the advisor

## 3. Test support (platform-test)

- [x] 3.1 `AnthropicStubs.withUsage(reply, input, output)` and a delayed conversation turn, with tests

## 4. Research agent

- [x] 4.1 `ResearchProperties.Run` with validation and `application.yml` defaults
- [x] 4.2 Rename `RunContext` to `ResearchRunContext`, composing the platform `RunContext`; register `RunBudgetAdvisor` on the research call; reminder skips a stopped run; adapter returns `ResearchRun.Stopped` before any other outcome; adapter unit tests for a stop and for the reminder not firing
- [x] 4.3 `ResearchRun.Stopped`, `ErrorCodes` 0006 to 0009 with `ErrorCodesTest`, mapper, `ERRORS.md`; controller test for a stopped run

## 5. Business tests

- [x] 5.1 `RunLimitsBusinessTest` (3 steps, 1,000 tokens): step limit, budget exhausted, stagnated, each 200 with outcome, code, run ID and no report, with the model request count
- [x] 5.2 `RunTimeoutBusinessTest` (1 s): timeout after a 1.5 s reply
