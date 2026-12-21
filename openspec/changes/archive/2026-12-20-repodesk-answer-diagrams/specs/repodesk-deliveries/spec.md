## MODIFIED Requirements

### Requirement: A reply already posted is not posted again
Before it answers a message it picked up, the agent SHALL look in the thread for a reply of its own that it did not record. When there is one, it SHALL record it and SHALL NOT answer again. A reply to another question in the thread SHALL NOT count, and neither SHALL a picture the agent uploaded.

#### Scenario: Stopped between the reply and its record
- **WHEN** the reply was posted, the agent stopped before it recorded that, and it starts again
- **THEN** the thread still has one reply, no model is called, and the ⏳ goes

#### Scenario: Another question in the thread
- **WHEN** the thread holds the agent's recorded reply to another question
- **THEN** the picked-up question is answered

#### Scenario: Thread unread
- **WHEN** Slack does not show the message or its thread at the pick-up
- **THEN** nothing is posted, and the next start tries again

#### Scenario: Picture of another answer in the thread
- **WHEN** the thread holds the agent's recorded reply to another question and the picture that followed it
- **THEN** the picked-up question is answered
