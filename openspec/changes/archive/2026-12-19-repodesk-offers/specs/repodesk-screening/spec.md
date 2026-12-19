## MODIFIED Requirements

### Requirement: A question is answered without a mention
The agent SHALL screen every new message a person writes in its channels. When the decision is "answer", it SHALL add ⏳ and reply in the thread as for a mention. When it is "offer", the message SHALL get 👀 and no text. When it is "ignore", nothing SHALL appear in the channel.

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

### Requirement: The agent introduces itself
When the agent joins a channel, it SHALL post one line that names the repository it answers from and says that it reads every message and that adding 👀 to its 👀 gets an answer, or, when nothing is screened, that it wants to be mentioned. It SHALL NOT answer messages from before it joined, and read one only as part of a thread in which someone writes after that. When someone else joins, it SHALL post nothing.

#### Scenario: Agent joins
- **WHEN** the agent is added to a channel
- **THEN** the channel gets that one line and nothing else

#### Scenario: Someone else joins
- **WHEN** a person joins the channel
- **THEN** nothing appears

## ADDED Requirements

### Requirement: Anyone accepts an offer, once
When anyone but the agent adds 👀 to a message with an open offer, the agent SHALL answer that message as it would a mention, with the earlier messages of its thread. An offer SHALL be answered once, however many people add 👀. The agent's own 👀, another emoji, and 👀 on a message without an open offer SHALL do nothing.

#### Scenario: Accepted
- **WHEN** a person adds 👀 to an offered message
- **THEN** the message gets ⏳, one reply in its thread, and the ⏳ goes

#### Scenario: Offer in a thread
- **WHEN** the offered message is a reply in a thread
- **THEN** the answer is in that thread, and the model gets the messages before it

#### Scenario: Several people
- **WHEN** more people add 👀, at the same moment or later
- **THEN** the thread has one reply

#### Scenario: No acceptance
- **WHEN** the agent's own 👀 arrives as an event, or someone adds another emoji, or adds 👀 to a message without an offer or to a file
- **THEN** nothing appears, and the offer stays open

### Requirement: An offer ends after 24 hours
An offer SHALL be accepted for 24 hours after it was made, a setting, and not later.

#### Scenario: Too late
- **WHEN** someone adds 👀 more than 24 hours after the offer
- **THEN** nothing appears in the channel

### Requirement: An offer holds no text
The agent SHALL keep only the IDs of an offered message and the end of the offer. It SHALL read the text from Slack when the offer is accepted and answer the message as it then stands. A message deleted since, or left without a question, SHALL get no reply.

#### Scenario: Edited since
- **WHEN** the message was edited between the offer and the 👀
- **THEN** the answer is to the new text

#### Scenario: Deleted since
- **WHEN** the message is gone
- **THEN** no reply is posted and no ⏳ stays

### Requirement: Failures around an offer
When Slack refuses the agent's 👀, there SHALL be no offer, nothing else SHALL appear, and the log SHALL hold the code. When Slack fails or does not answer, the 👀 may be visible, so the offer SHALL stay open. When the accepted message cannot be read, the thread SHALL get the fixed reply that asks for a new message.

#### Scenario: 👀 refused
- **WHEN** Slack refuses the reaction and a person adds 👀 later
- **THEN** nothing appears in the channel, and the log holds the code

#### Scenario: 👀 added, but the answer was lost
- **WHEN** Slack adds the 👀 and the call fails all the same, and a person then adds 👀
- **THEN** the message is answered

#### Scenario: Message unread
- **WHEN** an offer is accepted and Slack refuses to show the message
- **THEN** the thread gets that reply, the ⏳ goes, and no model is called
