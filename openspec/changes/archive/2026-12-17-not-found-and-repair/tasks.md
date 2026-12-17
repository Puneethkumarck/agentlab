## 1. Domain

- [x] 1.1 `ReportValidator` tests first for a not-answerable answer (valid with a missing part only; rejected with answer text or citations beside it; a blank missing part counts as absent, a missing part over 200 characters is rejected), then `FinalAnswer.missingPart` and the rules
- [x] 1.2 `RunOutcome.NOT_FOUND`, `ResearchRun.NotFound`

## 2. Engine

- [x] 2.1 `RepairingToolCallingManager` unit tests first (valid answer passes through; first invalid answer becomes a 0108 result with `returnDirect=false`; second invalid answer passes through; an invalid answer beside another tool call is repaired with the other result kept; unreadable arguments are repaired), then the decorator and its `BeanPostProcessor`
- [x] 2.2 `final_answer` gains `notAnswerable`; adapter maps a not-answerable answer to `NotFound`; adapter unit tests for not found, repaired and still invalid
- [x] 2.3 Prompt `research-system` v4

- [x] 2.4 `FinalAnswerReminderAdvisor`, inside the tool-calling advisor: a reply with no tool call and no final answer gets the one repair as a user message

## 3. API

- [x] 3.1 `ResearchResponse.missingPart`, `ErrorCodes.NOT_FOUND`, mapper, `ERRORS.md`; controller test for `NOT_FOUND`
- [x] 3.2 `@Size(max = 2000)` on the question; controller tests for empty and oversized questions with no engine call

## 4. Business tests

- [x] 4.1 A half-answerable question ends `NOT_FOUND` naming BTC/EUR; a repaired answer passes; an answer that stays invalid ends `INVALID_ANSWER` with `AGL-RES-0001`; an empty and an oversized question get 400 and no model request
