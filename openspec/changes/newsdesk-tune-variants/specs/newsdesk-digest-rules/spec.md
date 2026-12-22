## MODIFIED Requirements

### Requirement: Relevance rule shared by every variant
The relevance rule SHALL be one versioned prompt that names its three areas: stablecoins; onchain payments (tokenised money that moves or settles on a chain, and changes to a network where stablecoins or tokenised assets settle); and agentic payments made with stablecoins or tokenised money. It SHALL exclude payments news that belongs to none of them, upgrades of general chains, price moves and unrelated crypto news. Every variant SHALL use it, no keyword filter SHALL replace it, and it SHALL hold no publisher's text and no text of an eval's item. It SHALL give borderline examples taken from the owner's labels: each an invented event of the same kind as a labelled item, never its words. No prompt SHALL describe the digest as one about payments in general.

#### Scenario: In the request
- **WHEN** the baseline calls the model, or the `select` stage of the chain or the route, or a vote of the parallel variant, or the `plan` stage, or any stage of the evaluator-optimizer, does
- **THEN** the system prompt holds the relevance rule's text unchanged and the run records its version

#### Scenario: Rule changed after a digest was stored
- **WHEN** a digest was stored or a run was interrupted under an earlier version of the rule, and the same request comes again
- **THEN** the digest is built anew with the current rule

#### Scenario: Examples are not eval items
- **WHEN** the module's tests read the relevance rule
- **THEN** it holds no title and no teaser of a fixture day's item
