## ADDED Requirements

### Requirement: Eval on captured days
The eval SHALL run on a named set of days: the fixture days by default, or the development day. Each set SHALL have its own dataset, results file and transcripts. Captured days SHALL be read from the corpus folder `NEWSDESK_CORPUS_DIR` names, and the eval SHALL refuse to start without it. The fixture days SHALL always be read from this repository. The dataset and results of captured days SHALL hold dates and numbers only, never a publisher's text.

#### Scenario: Development day
- **WHEN** the eval is started for `development-day chain` with a corpus folder set
- **THEN** it runs the chain on 2026-12-19 from that folder, stops above $3, and writes to `evals/development-day-results.md`

#### Scenario: No corpus folder
- **WHEN** the eval is started for `development-day` without `NEWSDESK_CORPUS_DIR`
- **THEN** it stops with an error naming the setting, before any model call

#### Scenario: Fixture days with a corpus folder set
- **WHEN** `NEWSDESK_CORPUS_DIR` is set and the eval is started for `chain` alone
- **THEN** it runs the fixture days of this repository
