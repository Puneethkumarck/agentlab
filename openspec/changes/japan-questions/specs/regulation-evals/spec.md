## ADDED Requirements

### Requirement: Questions about Japanese law
The dataset SHALL hold twelve questions added with Japan's Payment Services Act, written with their key and marks from the law's text before any search or model has run on them. Among them SHALL be a definition, questions in everyday words, two that need a second provision, two near-misses, one whose answer stands in an order that is not held, one that compares Japanese with EU or US law, one that names no jurisdiction and needs a provision of each, and one about a jurisdiction whose law is not held. The key SHALL give the reason for each in a sentence. The earlier questions, their key and their marks SHALL stay as they are.

#### Scenario: Provisions exist
- **WHEN** the key lists a provision of Japan's act that the act does not hold, or a quote that the provision does not hold
- **THEN** a test fails and names the question and the provision

#### Scenario: Marks
- **WHEN** the key is read
- **THEN** the two that need a second provision are marked as deciding, and the other ten are not

#### Scenario: Checked by the owner
- **WHEN** the README describes the twelve
- **THEN** it says who has checked them

### Requirement: Japan's questions are a set of their own
The key SHALL put the twelve into a set of their own, whatever their kind. The comparison of the variants SHALL take only runs on the first and on the harder questions, and SHALL refuse a run that holds Japan's.

#### Scenario: Near-miss on Japan
- **WHEN** a near-miss is in Japan's set
- **THEN** it does not count among the harder questions

#### Scenario: Run on Japan's questions
- **WHEN** the comparison is given a run on Japan's questions
- **THEN** it refuses and names the run

## MODIFIED Requirements

### Requirement: Going on with a run does not mix the two sets
The eval SHALL refuse to ask further questions in a saved run that holds every question of some sets and none of the others, and SHALL name the sets that need a run of their own.

#### Scenario: Run from before the harder questions
- **WHEN** the eval is told to go on with a complete run over the first questions
- **THEN** it refuses, and no question is asked

#### Scenario: Run from before Japan's questions
- **WHEN** the eval is told to go on with a run that holds the first and the harder questions and none on Japan
- **THEN** it refuses and names Japan's questions
