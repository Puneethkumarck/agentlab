## ADDED Requirements

### Requirement: Reply to step
`platform-core` SHALL provide one function that turns a model reply into its `Step` (the set of tool calls, with JSON arguments in canonical form) and one that gives its total tokens (zero when the reply has no usage), used by the budget advisor and by any hand-written loop.

#### Scenario: Same step from both callers
- **WHEN** a reply asks for `search({"q":"a","n":1})` and `search({})`
- **THEN** the function gives the step with `search({"n":1,"q":"a"})` and `search({})`, whichever loop calls it
