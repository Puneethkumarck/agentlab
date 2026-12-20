## MODIFIED Requirements

### Requirement: A question is answered without a mention
The agent SHALL screen every new message a person writes in its channels, until the daily cap is reached (`repodesk-daily-cap`). When the decision is "answer", it SHALL add ⏳ and reply in the thread as for a mention. When it is "offer", the message SHALL get 👀 and no text. When it is "ignore", nothing SHALL appear in the channel.

#### Scenario: Question the repository can answer
- **WHEN** a message is screened and the decision is "answer"
- **THEN** the message gets ⏳, one reply in its thread, and the ⏳ goes

#### Scenario: Unsure
- **WHEN** the decision is "offer"
- **THEN** the message gets 👀 and no text, and no model writes an answer

#### Scenario: Anything else
- **WHEN** the decision is "ignore"
- **THEN** nothing appears in the channel

#### Scenario: Follow-up in a thread
- **WHEN** someone writes in a thread without a mention
- **THEN** the screening gets the earlier messages of the thread, and so does the answer

### Requirement: Anyone accepts an offer, once
When anyone but the agent adds 👀 to a message with an open offer, the agent SHALL answer that message as it would a mention, with the earlier messages of its thread. An offer SHALL be answered once, however many people add 👀. The agent's own 👀, another emoji, and 👀 on a message without an open offer SHALL do nothing. Once the daily cap is reached, 👀 SHALL do nothing either, and the offer SHALL stay open for the rest of its time.

#### Scenario: Accepted
- **WHEN** a person adds 👀 to an offered message
- **THEN** the message gets ⏳, one reply in its thread, and the ⏳ goes

#### Scenario: Offer in a thread
- **WHEN** the offered message is a reply in a thread
- **THEN** the answer is in that thread, and the model gets the messages before it

#### Scenario: Several people
- **WHEN** more people add 👀, at the same moment or later
- **THEN** the thread has one reply

#### Scenario: Cap reached
- **WHEN** a person adds 👀 to an offered message after the daily cap was reached
- **THEN** nothing appears, and the offer can still be accepted the next day, within its 24 hours

#### Scenario: No acceptance
- **WHEN** the agent's own 👀 arrives as an event, or someone adds another emoji, or adds 👀 to a message without an offer or to a file
- **THEN** nothing appears, and the offer stays open
