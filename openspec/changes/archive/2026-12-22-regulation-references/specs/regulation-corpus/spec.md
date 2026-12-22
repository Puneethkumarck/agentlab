# Spec Delta

## ADDED Requirements

### Requirement: The corpus holds the law's structure
The stored corpus SHALL hold, for each act, its titles and chapters with the articles in each, its references with where each one leads, and its defined terms. They SHALL be stored and replaced in the same transaction as the provisions. The parser's version SHALL change with this, so that a corpus stored before is replaced at the next start.

#### Scenario: Graph stored
- **WHEN** a corpus has been stored
- **THEN** the references, defined terms and divisions of each act can be read from the agent's schema

#### Scenario: Stored by an earlier parser
- **WHEN** the agent starts with a corpus that an earlier version of the parser stored
- **THEN** the corpus is stored again, now with references and defined terms
