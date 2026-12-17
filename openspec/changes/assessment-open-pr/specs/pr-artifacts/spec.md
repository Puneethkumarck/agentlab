## ADDED Requirements

### Requirement: Assessment State line
The Assessment SHALL state whether the pull request is open or merged. On a merged pull request it SHALL give the merge date, the login of whoever merged it and the merge commit, as before. On an open pull request it SHALL say `open`, without a date or merge commit.

#### Scenario: Open pull request
- **WHEN** `assessment.py` runs on a pull request with no `mergedAt`
- **THEN** it writes the assessment, and its State line starts `- **State:** open;`

#### Scenario: Merged pull request
- **WHEN** `assessment.py` runs on a pull request merged on 2026-12-17 by `octocat` as `abc1234`
- **THEN** its State line starts `- **State:** merged 2026-12-17 by @octocat as `abc1234`;`
