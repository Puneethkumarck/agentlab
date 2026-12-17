# prompt-registry Specification

## Purpose

Keeps every prompt as a versioned resource loaded by ID and version, so no prompt text sits in Java and each run can say which prompt version it used.

## Requirements

### Requirement: Load a prompt by ID and version
The prompt registry SHALL load the prompt `<id>` at `<version>` from the classpath resource `prompts/<id>/<version>.md`.

#### Scenario: Known prompt
- **WHEN** `research-system` v1 is requested
- **THEN** the registry returns its text with ID `research-system` and version `v1`

#### Scenario: Unknown prompt
- **WHEN** a prompt ID or version with no resource is requested
- **THEN** the registry fails with a prompt-not-found error naming the ID and version

### Requirement: Runs record the prompt version
Each research run SHALL record the ID and version of every prompt it loads (the system prompt and the question prompt) with its run ID.

#### Scenario: Run log
- **WHEN** a question runs
- **THEN** the run's log line carries the run ID, `research-system@v1` and `research-question@v1`
