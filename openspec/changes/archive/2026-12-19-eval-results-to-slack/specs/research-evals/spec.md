## ADDED Requirements

### Requirement: Eval results in Slack
After each eval run, scheduled or manual, the `eval` workflow SHALL post one message to Slack with each loop's pass rate, groundedness, cost per task and p95 latency, whether the gated loop passed, and a link to the run. It SHALL show only rows this job wrote and SHALL name a loop that wrote none as not finished. The webhook URL SHALL come from the repository secret `SLACK_EVALS_WEBHOOK`, SHALL be readable by the posting step only and SHALL never be printed. Posting SHALL never change the job's result.

#### Scenario: Both loops finished
- **WHEN** both loops wrote their row and the gated step succeeded
- **THEN** one message says the gated loop passed, gives both loops' numbers and links to the run

#### Scenario: Gated loop below threshold
- **WHEN** the gated loop wrote its row and its step failed
- **THEN** the message says the gated loop failed and gives its numbers

#### Scenario: One loop stopped
- **WHEN** only one loop wrote a row
- **THEN** the message gives that loop's numbers and says the other did not finish

#### Scenario: No eval run finished
- **WHEN** the key check failed, or both loops stopped, or the job timed out before a row was written
- **THEN** the message says no eval run finished and holds no numbers

#### Scenario: No secret
- **WHEN** the secret is empty or is not a Slack webhook URL
- **THEN** nothing is sent, the log says so without the value, and the job's result does not change

#### Scenario: Slack fails
- **WHEN** Slack answers with an error or cannot be reached
- **THEN** the log says the message was not sent, without the webhook URL, and the job's result does not change

#### Scenario: Script checked offline
- **WHEN** `make fast` runs
- **THEN** the script's tests run without sending anything, and a test fails if another step can read the webhook or the script's columns differ from the results table's
