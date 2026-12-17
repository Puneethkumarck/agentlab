# pr-artifacts Specification

## Purpose

TBD - created by archiving change assessment-open-pr. Update Purpose after archive.

## Requirements

### Requirement: Assessment State line
The Assessment SHALL state whether the pull request is open, merged or closed without merging. On a merged pull request it SHALL give the merge date, the login of whoever merged it and the merge commit, as before. On an open pull request it SHALL say `open`, and on one closed without merging `closed without merging`, without a date or merge commit. The state comes from `gh pr view`'s `state` field.

#### Scenario: Open pull request
- **WHEN** `assessment.py` runs on a pull request with no `mergedAt`
- **THEN** it writes the assessment, and its State line starts `- **State:** open;`

#### Scenario: Pull request closed without merging
- **WHEN** `assessment.py` runs on a pull request whose state is `CLOSED`
- **THEN** its State line starts `- **State:** closed without merging;`

#### Scenario: Merged pull request
- **WHEN** `assessment.py` runs on a pull request merged on 2026-12-17 by `octocat` as `abc1234`
- **THEN** its State line starts `- **State:** merged 2026-12-17 by @octocat as `abc1234`;`
