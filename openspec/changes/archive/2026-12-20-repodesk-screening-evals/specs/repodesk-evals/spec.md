## ADDED Requirements

### Requirement: Screening is scored on its decision alone
The screening eval SHALL give each message of its dataset, with the thread its case gives, to the screener the agent runs, and SHALL compare the decision with the expected one. Nothing SHALL be posted and no answer SHALL be written. A screening that fails SHALL count as no decision.

#### Scenario: Message in a thread
- **WHEN** a case gives earlier messages
- **THEN** the screener gets them as it would from Slack

#### Scenario: Screening fails
- **WHEN** the decision model fails for a message to ignore
- **THEN** the message does not count as rightly ignored, and the eval fails

### Requirement: Screening bars
The eval SHALL fail when a message to ignore is answered, and SHALL fail when more than 1 in 20 messages to ignore get an offer. Each bar SHALL be reported on its own. Messages to offer on and missed questions SHALL be reported and SHALL NOT fail the eval.

#### Scenario: One interruption
- **WHEN** one message to ignore is answered
- **THEN** the eval fails

#### Scenario: One offer too many
- **WHEN** 2 of 22 messages to ignore get an offer
- **THEN** the eval fails

#### Scenario: Missed question
- **WHEN** every message to ignore is ignored and a question is ignored too
- **THEN** the eval passes and reports one missed question

### Requirement: Screening results table
The eval SHALL write one row per model and screening prompt version, replacing an earlier one of the same pair: messages to ignore that were answered or got an offer, questions that were missed or only got an offer, decisions on messages to offer on, the cost per message, the median time and the date. A second table SHALL hold each wrong decision with its probability and that of the expected one.

#### Scenario: Wrong decision
- **WHEN** a message to ignore gets an offer
- **THEN** the second table holds its case, both decisions and both probabilities

### Requirement: Local screening task
The screening eval SHALL be a Gradle task that neither gate runs, that is skipped without `TYPESAFE_API_KEY` unless it scores a saved run, and that stops above $1 a run. A saved run SHALL be scored again without a call.

#### Scenario: Labels corrected
- **WHEN** a saved run is scored after a label was corrected
- **THEN** no model is called, and the row shows the new figures
