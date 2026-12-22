# Spec Delta

## ADDED Requirements

### Requirement: The retrieval report shows the size of the results
The retrieval report SHALL show how many characters the first 5 and the first 20 provisions of the merged list hold with their whole text, for the median question and for the largest, since `one-search` gives that text to the model.

#### Scenario: Size chosen before paying
- **WHEN** the report is written
- **THEN** it shows the share of needed provisions and the characters for both sizes, without a key

## MODIFIED Requirements

### Requirement: Each variant has its own path rules
The rules for the path SHALL belong to a variant. For `one-search` the model makes no lookup. For the others there SHALL be a lookup, and only the variant's tools are used: for `search` the first is a search, for `graph` a search or a term looked up. Reading or following an address that no lookup returned SHALL be allowed after that, since the law's text names provisions.

#### Scenario: Answer from memory
- **WHEN** the model reads an address, or follows its references, before any search or term
- **THEN** the question fails, whatever the answer says

#### Scenario: Term first
- **WHEN** a run of `graph` begins by looking up a term
- **THEN** the path rule is met

#### Scenario: No lookup
- **WHEN** a run of `one-search` answers without a tool call
- **THEN** the path rule is met
