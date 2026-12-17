# Tasks

## 1. Platform

- [ ] 1.1 `ModelReplies` tests first (step from parallel calls with canonical JSON, non-JSON arguments kept, tokens from usage, zero without usage or reply), then the class; `RunBudgetAdvisor` uses it

## 2. Research: shared pieces and selection

- [ ] 2.1 `ResearchProperties.Loop` with default and test; `application.yml`; `ResearchEngineConfiguration` picking the primary engine, with a test for each value
- [ ] 2.2 Extract `ResearchPrompts` and `ResearchRunContext.outcome(validator)` from `FrameworkLoopResearchAdapter`; its tests stay green

## 3. Hand-written loop

- [ ] 3.1 `HandWrittenLoopResearchAdapter` unit tests first with a scripted ChatModel (answered after a tool, tools run once, assistant message instance passed back unchanged, reminder once, invalid answer repaired, step limit, stagnation, budget before goal, not found), then the adapter

## 4. Business tests under both loops

- [ ] 4.1 `businessTestHandWrittenLoop` task in `agents/research/build.gradle`, wired into `check`; run both business suites once
