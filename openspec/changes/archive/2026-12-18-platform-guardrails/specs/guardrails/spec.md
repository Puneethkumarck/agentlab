## MODIFIED Requirements

### Requirement: Guards fail closed
A guard that throws or does not decide within its timeout (`agentlab.guard.timeout`, default 1 s) SHALL count as a refusal: the run ends `GUARD_TRIPPED` (AG-G4).

#### Scenario: Guard throws
- **WHEN** any input or output guard throws
- **THEN** the run ends `GUARD_TRIPPED`, not with an error response

#### Scenario: Guard hangs
- **WHEN** a guard takes longer than its timeout
- **THEN** the run ends `GUARD_TRIPPED`
