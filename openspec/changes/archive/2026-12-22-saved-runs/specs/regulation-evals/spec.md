## ADDED Requirements

### Requirement: Eval runs start fresh
The eval and the recording SHALL send no `savedRunId`, so a saved step never makes a run look cheap or fast.

#### Scenario: Asked twice
- **WHEN** the eval asks the same question twice with `langgraph`
- **THEN** each is a run of its own that asks the model for every step
