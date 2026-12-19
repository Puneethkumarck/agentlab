## MODIFIED Requirements

### Requirement: The stand-in serves every allowed tool from the copy
The stand-in SHALL answer each tool on the agent's allowlist, with each method the agent uses, from the copy, in the shape the pinned server returns, and never say that it is a stand-in: files, folders and near misses, code search, issues and their comments, pull requests with their changed files, reviews and comments, CI runs with filters, jobs and job logs. Lists and searches SHALL honour their pages, totals and field lists.

#### Scenario: Code search
- **WHEN** code is searched for words, a quoted phrase, or with `path:`, `filename:`, `extension:` or `language:`
- **THEN** the files that hold every word, ignoring case, and fit the qualifiers come back with the passages that matched

#### Scenario: Issue search
- **WHEN** the agent searches issues or pull requests with words and the qualifiers for state, label, person, milestone, branch and dates
- **THEN** the items that fit come back, newest first, with the total; a word is found in the singular and the plural

#### Scenario: A qualifier the stand-in does not know
- **WHEN** a search uses another qualifier, `OR`, `@me` or a relative date
- **THEN** the stand-in answers with an error that names it

#### Scenario: A failed run without a log
- **WHEN** the log of a failed job is asked for and GitHub had none
- **THEN** the stand-in answers as GitHub does for a missing log

#### Scenario: A log that was left out
- **WHEN** the log of a job that passed is asked for
- **THEN** the stand-in says that no log was kept because the job did not fail, and the agent does not take it for a log GitHub lost

## ADDED Requirements

### Requirement: Issue search as the pinned server does it
The stand-in's `search_issues` SHALL find nothing for free words, as version 2.4.1 did on 2026-12-19, and its `search_pull_requests` SHALL return issues when the query excludes pull requests.

#### Scenario: Free words
- **WHEN** `search_issues` is called with a word that an issue holds
- **THEN** it finds nothing

#### Scenario: Pull requests excluded
- **WHEN** `search_pull_requests` is called with `is:issue -is:pr` and that word
- **THEN** it returns the issue
