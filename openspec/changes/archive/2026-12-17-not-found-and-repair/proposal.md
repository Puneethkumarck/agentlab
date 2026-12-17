## Why

Today a question the sources cannot answer ends in a guess or an invalid answer, and one malformed final answer ends the run with no chance to fix it. Issue #7 asks for three things:
- a "not found" outcome that names the missing part;
- one repair attempt for a final answer that breaks its rules;
- a malformed request rejected before any model call.

## What Changes

- `final_answer` gains `notAnswerable`: the part of the question the sources cannot answer. Such a run ends `NOT_FOUND` (200, code `AGL-RES-0005`, run ID and missing part, no report). A partly answerable question ends the same way.
- A final answer that fails validation goes back to the model once, as the `final_answer` tool result. It carries code `AGL-RES-0108`, the problems and what to change. The repair stays in the same tool-calling loop and the same run budget. A second failure ends `INVALID_ANSWER` (`AGL-RES-0001`).
- Validation also checks a not-answerable answer: the missing part must be given, with no answer text and no citations beside it.
- An empty question, or one longer than 2,000 characters, gets a 400 with the `ApiError` body (`AGL-RES-0003`), and no model call is made.
- `research-system` v4 says how to answer "not found".

## Capabilities

### New Capabilities

None.

### Modified Capabilities
- `research-api`: not-found outcome, repair, question size limit.

## Impact

Covers:
- `platform-core` `RunOutcome`;
- the research domain (`FinalAnswer`, `ReportValidator`, `ResearchRun`);
- the engine (`final_answer` arguments, a repairing `ToolCallingManager` decorator, and its wiring);
- the API (`ResearchResponse.missingPart`, the request size limit);
- the prompt;
- tests at each tier.
