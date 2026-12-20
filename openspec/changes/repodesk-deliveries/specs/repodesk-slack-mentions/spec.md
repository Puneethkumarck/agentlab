## MODIFIED Requirements

### Requirement: Events are acknowledged before the work starts
The agent SHALL acknowledge every event before it does anything in the channel, but a message or the acceptance of an offer only once it is saved (`repodesk-deliveries`). When the acknowledgement cannot be sent, the work SHALL start all the same. Work on one message SHALL NOT delay another.

#### Scenario: Order
- **WHEN** a mention arrives
- **THEN** its acknowledgement reaches Slack before the ⏳

#### Scenario: Slow reply
- **WHEN** the reply to one mention is still being posted and a second mention arrives
- **THEN** the second is acknowledged and answered first

#### Scenario: Acknowledgement lost
- **WHEN** the socket closes before the acknowledgement of a saved mention is sent
- **THEN** the mention is answered all the same
