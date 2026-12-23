# Delta: local-stack

## RENAMED Requirements

- FROM: `### Requirement: The news desk runs on the fixture days`
- TO: `### Requirement: The news desk reads the fixture days or a corpus`

## MODIFIED Requirements

### Requirement: The news desk reads the fixture days or a corpus
The stack's news desk SHALL read the fixture days, or the captures of the corpus folder that `NEWSDESK_CORPUS_DIR` names, mounted read-only. It SHALL have a host port of its own, a readiness health check and images pinned by tag and digest. Its environment SHALL hold only the Anthropic key, its Slack settings, the corpus folder, the host and password of Postgres and the OTLP settings. Its README SHALL say how to ask for a digest.

#### Scenario: Compose file
- **WHEN** the compose file and the news desk's Dockerfile are read
- **THEN** the news desk's check asks `/actuator/health/readiness`, its environment is exactly the Anthropic key, its Slack tokens and channel, the corpus folder inside the container, Postgres's host and password and the OTLP settings, and every image has a version tag other than `latest`

#### Scenario: Digest in the stack
- **WHEN** the owner asks the stack's news desk for 2026-02-03 without naming a corpus
- **THEN** it answers `NOT_FOUND` from the fixture days, without a model call

#### Scenario: New capture
- **WHEN** a capture lands in the named corpus folder
- **THEN** the news desk reads it without a restart

#### Scenario: Folder that does not exist
- **WHEN** `NEWSDESK_CORPUS_DIR` names a folder without captures
- **THEN** the news desk does not start, and Docker names the folder

## ADDED Requirements

### Requirement: The news desk takes Slack settings of its own
The stack's news desk SHALL take its two Slack tokens and its channel from the shell under names of their own, apart from the team Slack agent's, and SHALL start without them. Its README SHALL say, step by step, how to set up Slack and the corpus.

#### Scenario: Without Slack settings
- **WHEN** the stack starts without them
- **THEN** the news desk reports healthy and its log names the missing settings
