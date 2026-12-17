## ADDED Requirements

### Requirement: Empty reply repaired like a reply without a final answer
A model reply that carries nothing (no generation, or no text and no tool call) SHALL count as a reply that ended with no tool call: it SHALL use the run's one repair, the repair request SHALL add no assistant message for it, and an empty reply after the repair SHALL end the run `INVALID_ANSWER` with `AGL-RES-0001`. It SHALL never end the run with a 500, under either loop.

#### Scenario: Empty reply repaired
- **WHEN** the model's first reply is `{"content": [], "stop_reason": "end_turn"}` and its second calls `final_answer` with only `notAnswerable`
- **THEN** the second request ends with the `AGL-RES-0108` user message and holds no assistant message, and the response is 200 `NOT_FOUND` with `AGL-RES-0005`, under both loops

#### Scenario: Empty reply after the repair
- **WHEN** the model replies with empty content twice
- **THEN** the response is 200 `INVALID_ANSWER` with `AGL-RES-0001` after exactly two model requests, never a 500, under both loops
