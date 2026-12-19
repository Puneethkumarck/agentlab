## ADDED Requirements

### Requirement: Issue search as the pinned server does it
The stand-in's `search_issues` SHALL find nothing for free words, as version 2.4.1 did on 2026-12-19, and its `search_pull_requests` SHALL return issues when the query excludes pull requests.

#### Scenario: Free words
- **WHEN** `search_issues` is called with a word that an issue holds
- **THEN** it finds nothing

#### Scenario: Pull requests excluded
- **WHEN** `search_pull_requests` is called with `is:issue -is:pr` and that word
- **THEN** it returns the issue
