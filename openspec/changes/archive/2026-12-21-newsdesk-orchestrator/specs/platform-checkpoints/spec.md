## ADDED Requirements

### Requirement: A child run saves for its parent
A child run SHALL find and save stage outputs in its parent's checkpoints, with the parent's usage. A workflow SHALL be able to read a saved output without starting a call or a child run for it; an output that no longer passes the stage's rules SHALL count as not saved.

#### Scenario: Usage beside a child's checkpoint
- **WHEN** a run made one call, and then its child made one and saved its output
- **THEN** the saved usage is two steps and the tokens of both

#### Scenario: Saved output that breaks a rule
- **WHEN** a saved output does not pass its stage's rules
- **THEN** reading it gives nothing and makes no call
