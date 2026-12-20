## MODIFIED Requirements

### Requirement: An offer ends after 24 hours
An offer SHALL be accepted for 24 hours after it was made, a setting, and not later. A restart of the agent SHALL NOT end it or make it longer.

#### Scenario: Too late
- **WHEN** someone adds 👀 more than 24 hours after the offer
- **THEN** nothing appears in the channel

#### Scenario: Accepted after a restart
- **WHEN** the agent restarts after an offer, and someone then adds 👀 within 24 hours of it
- **THEN** the message is answered

#### Scenario: Too late after a restart
- **WHEN** the agent restarts after an offer, and someone adds 👀 more than 24 hours after it
- **THEN** nothing appears in the channel

### Requirement: An offer holds no text
The agent SHALL keep only the IDs and status of an offered message and the end of the offer. It SHALL read the text from Slack when the offer is accepted and answer the message as it then stands. A message deleted since, or left without a question, SHALL get no reply.

#### Scenario: Edited since
- **WHEN** the message was edited between the offer and the 👀
- **THEN** the answer is to the new text

#### Scenario: Deleted since
- **WHEN** the message is gone
- **THEN** no reply is posted and no ⏳ stays
