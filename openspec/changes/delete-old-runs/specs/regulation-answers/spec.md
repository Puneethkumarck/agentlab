## ADDED Requirements

### Requirement: Saved runs are deleted after a set time
The agent SHALL delete each saved run that began more than `regulation.saved-runs.keep-days` days ago, 30 by default, with its question, steps and outcome. It SHALL do so when it starts and once a day, whatever variant is in use. A run that holds its ID, or whose lease ran out less than a day ago, SHALL be left alone, whatever its age. Several instances SHALL be able to do so at once without harm. The README SHALL say how long questions are kept.

#### Scenario: Old runs
- **WHEN** the agent starts with one saved run of 31 days and one of 29 days
- **THEN** nothing of the first is left in any table, and the second is as it was

#### Scenario: Variant that saves nothing
- **WHEN** the agent starts with the variant `graph` and a saved run of 31 days
- **THEN** that run is deleted

#### Scenario: Still going
- **WHEN** a run that began 31 days ago holds its ID
- **THEN** it is not deleted, and it is once it has freed its ID and the agent cleans up again

#### Scenario: Two instances
- **WHEN** two instances start at once with old runs in the database
- **THEN** both start, and the old runs are gone

### Requirement: The time to keep saved runs is checked at the start
`regulation.saved-runs.keep-days` SHALL be a whole number from 1 to 3,650. Any other value SHALL stop the start with a message that names the setting, and for a whole number also the allowed values.

#### Scenario: Nonsense
- **WHEN** the setting is 0, negative, above 3,650 or not a number
- **THEN** the agent does not start, and the message names the setting
