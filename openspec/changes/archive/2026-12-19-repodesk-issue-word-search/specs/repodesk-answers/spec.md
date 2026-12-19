## ADDED Requirements

### Requirement: An issue is found by its words
A search for issues SHALL use GitHub's normal search, which finds the issues that hold every word, and SHALL return no pull request. Quoted phrases, `OR`, `NOT`, a leading `-`, parentheses and qualifiers SHALL reach GitHub as the model wrote them. The tool's description SHALL not ask the model for natural language.

#### Scenario: Word in an issue
- **WHEN** the model searches issues for a word that one of them holds
- **THEN** it gets that issue, with a source to cite

#### Scenario: Other forms
- **WHEN** the query holds a phrase in quotes, `OR`, `NOT`, `-word` or a qualifier
- **THEN** GitHub's server gets it unchanged
