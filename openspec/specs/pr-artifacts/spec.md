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

### Requirement: Every changed file is counted
The Assessment, its chart and the Code Tour SHALL count and list every changed file of the pull request, also when there are more than 100, up to the 3,000 files GitHub lists for a pull request.

#### Scenario: More than 100 files
- **WHEN** the artifacts of a pull request with 116 changed files are made
- **THEN** the Assessment's Size line and the Code Tour both say 116 files, and the lines of all 116 are counted

### Requirement: A diff in any encoding renders
The Code Tour SHALL render a diff that holds bytes that are not valid UTF-8, with those bytes replaced.

#### Scenario: Windows-1252 file
- **WHEN** a changed line holds the Windows-1252 byte `0x92`
- **THEN** the Code Tour shows that line with the replacement character in its place
