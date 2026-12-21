## ADDED Requirements

### Requirement: A child run spends a share of its parent
A run SHALL be able to start a known number of child runs. When a child starts, its token budget SHALL be the parent's tokens that are neither used nor held by a running child, divided equally among the children not yet started, itself included; its timeout SHALL be the time the parent has left. When a child ends, what it did not use SHALL be free for the next ones. A child SHALL NOT make another call once its tokens reach its share. No child SHALL start when the parent has stopped, or has no step, token or time left; the parent then stops with that limit.

#### Scenario: Equal shares
- **WHEN** a parent with 1,000 tokens left starts two of five children
- **THEN** each gets 200

#### Scenario: Unused tokens return
- **WHEN** the first child of two used 100 of its 500 tokens and ended before the second started
- **THEN** the second gets 900

#### Scenario: Share used up
- **WHEN** a child's reply takes its tokens to its share
- **THEN** the child stops with `BUDGET_EXHAUSTED`, and the parent has not

#### Scenario: Nothing left
- **WHEN** the parent has used its token budget and a child would start
- **THEN** none starts and the parent stops with `BUDGET_EXHAUSTED`

### Requirement: A child's use counts as its parent's
Every step, token and model call of a child run SHALL count for its parent at once. The parent's step cap, token budget, timeout and stop SHALL bind the child before each of its calls. Whoever started the child SHALL be able to end the parent with the child's outcome; that stop SHALL be audited under the parent's ID, and the child's own stop under the child's. A guard's decision about a child's text SHALL be audited under the parent's ID, the one a client knows. A child run SHALL NOT start children.

#### Scenario: Parent's step cap
- **WHEN** the parent has one step left and two children each want to call the model
- **THEN** one call is made and the other child stops with `STEP_LIMIT`

#### Scenario: Parent stopped
- **WHEN** a run was ended with the outcome of one child and another child wants to make its repair call
- **THEN** that call is not made

#### Scenario: Usage
- **WHEN** two children made one call each
- **THEN** the parent has two steps more, their tokens and both calls
