## MODIFIED Requirements

### Requirement: Relevance rule shared by every variant
The relevance rule SHALL be one versioned prompt that names its four areas (stablecoins, the movement of money, agentic payments, onchain payments), excludes price moves and unrelated crypto news, and gives borderline examples taken from the owner's labels. An example SHALL be an invented event of the same kind as a labelled item, never its words. Every variant SHALL use the rule, no keyword filter SHALL replace it, and it SHALL hold no publisher's text and no text of an eval's item.

#### Scenario: In the request
- **WHEN** the baseline calls the model, or the `select` stage of the chain or the route, or a vote of the parallel variant, or the `plan` stage, or any stage of the evaluator-optimizer, does
- **THEN** the system prompt holds the relevance rule's text unchanged and the run records its version

#### Scenario: Examples are not eval items
- **WHEN** the module's tests read the relevance rule
- **THEN** it holds no title and no teaser of a fixture day's item
