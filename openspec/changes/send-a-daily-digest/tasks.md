# Tasks

## 1. The record

- [ ] 1.1 Migration: the lock table and the unique index; the schema test lists the table
- [ ] 1.2 Whether a day counts as sent, and a row written only when it does not, with tests for each status and for two at once

## 2. The daily message

- [ ] 2.1 The recent news days, from either end, with unit tests
- [ ] 2.2 The use case, with unit tests: no Slack, too early, nothing to send, a digest being built, an unavailable model
- [ ] 2.3 The job, its lock and its settings; a test for its interval

## 3. Proof

- [ ] 3.1 Business tests with a clock the test moves: not before 07:00, once, after a restart, after a crash, two instances, a requested day, a refused message, no Slack, fixture days with today's date
- [ ] 3.2 `README.md`, `THREAT-MODEL.md`
