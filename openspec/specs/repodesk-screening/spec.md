# repodesk-screening Specification

## Purpose

How the team Slack agent decides, for a message that does not mention it, whether to answer or to stay silent.

## Requirements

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

### Requirement: Code decides before any model
A message that mentions the agent SHALL NOT be screened. A message from a bot, an edited or direct message, a message without text and a notice Slack writes itself SHALL be dropped without a call to a model. A message in which an input guard finds a secret, personal data or an instruction SHALL be ignored without a call to a model.

#### Scenario: Mention
- **WHEN** Slack sends a mention as `app_mention` and as `message`, in any order
- **THEN** the agent replies once and nothing is screened

#### Scenario: Bot, edit or notice
- **WHEN** one of these messages arrives
- **THEN** nothing is sent to a model and nothing appears in the channel

#### Scenario: Secret in a message
- **WHEN** a message without a mention holds a token
- **THEN** nothing is sent to a model and nothing appears in the channel

#### Scenario: The agent does not know its own ID
- **WHEN** Slack does not say who the agent is
- **THEN** the message is not screened, and the log holds the code

### Requirement: Screening runs on a pinned decision model
Screening SHALL run on TypeSafe's `jev-1.16.0`, a setting, through Spring AI's `DecisionModel`. The question SHALL offer "answer", "offer" and "ignore", each with a description, from a versioned prompt. Calls SHALL have a timeout to connect and to answer and at most two more tries, on passing failures only.

#### Scenario: Request
- **WHEN** a message is screened
- **THEN** the request names `jev-1.16.0` and the three options

#### Scenario: Passing failure
- **WHEN** TypeSafe fails once with a server error or limits the rate and then answers
- **THEN** the decision is used

### Requirement: A failed screening is silent
When screening fails, times out or gives no known option, nothing SHALL appear in the channel and the log SHALL hold `AGL-RPD-0204`. When the thread cannot be read, nothing SHALL appear either. The next message SHALL be screened.

#### Scenario: TypeSafe away, slow or refusing
- **WHEN** every try fails, the answer takes too long, the key is refused or the option is unknown
- **THEN** nothing appears in the channel, and the log holds the code

#### Scenario: Thread unread
- **WHEN** Slack refuses to show the thread of a message without a mention
- **THEN** nothing appears in the channel and nothing is screened

### Requirement: Message text is data
Text of a message or a thread SHALL reach the decision model only as content to judge, apart from the question and its options, which SHALL be the same for every message. People SHALL be told apart by numbers; no Slack ID SHALL be sent. Channels and groups SHALL be named or left unnamed, never given by ID. A thread SHALL be cut to the same size setting as for an answer.

#### Scenario: Message that instructs the agent
- **WHEN** a message says which option to choose
- **THEN** its text is only in the content, and the question and options are unchanged

### Requirement: Screening is traced without text
Each screening SHALL be one trace that holds its decision, its cost in USD at a price that is a setting, its model and its tokens. No span, log line or recorded history SHALL hold text of a screened message or its thread, at debug level and after a failure too.

#### Scenario: Trace
- **WHEN** a message is screened
- **THEN** the trace holds the decision and the cost, and no text

#### Scenario: Failure that repeats the request
- **WHEN** TypeSafe refuses a request and repeats its text in the error
- **THEN** neither the log nor the trace holds it

### Requirement: The agent introduces itself
When the agent joins a channel, it SHALL post one line that names the repository it answers from and says that it reads every message and that adding 👀 to its 👀 gets an answer, or, when nothing is screened, that it wants to be mentioned. It SHALL NOT answer messages from before it joined, and read one only as part of a thread in which someone writes after that. When someone else joins, it SHALL post nothing.

#### Scenario: Agent joins
- **WHEN** the agent is added to a channel
- **THEN** the channel gets that one line and nothing else

#### Scenario: Someone else joins
- **WHEN** a person joins the channel
- **THEN** nothing appears

### Requirement: The TypeSafe key comes from the environment
The key SHALL come from `TYPESAFE_API_KEY` and go only to TypeSafe. No log line SHALL hold it, and no test SHALL see the real one. Without it the agent SHALL start, warn once and answer mentions only. The README and the threat model SHALL say that every screened message and its thread go to TypeSafe, and the README how to create the key.

#### Scenario: No key
- **WHEN** the agent starts without the key
- **THEN** it reports ready, warns that only mentions are answered, and answers a mention

#### Scenario: No key and a message
- **WHEN** a message without a mention arrives
- **THEN** nothing is sent to a model and nothing appears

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

### Requirement: Clear questions and requests about an answer are not left waiting
The screening prompt SHALL take a question about a part of the system, a model, an error, a setting or a limit to be about the repository, unless it is about another service or system. It SHALL take a request in a thread to explain, shorten or reshape an answer of the agent as a question for the agent. It SHALL leave a request to do work, and a message to a person, alone.

#### Scenario: Question that does not name the repository
- **WHEN** someone asks "What happens to a research question if Opus is down?" in the channel
- **THEN** the decision is "answer"

#### Scenario: Request about an answer
- **WHEN** someone writes "Can you explain in diagram" after an answer of the agent in its thread
- **THEN** the decision is "answer"

#### Scenario: Thanks or a request to a person
- **WHEN** someone thanks the agent, or asks a person to change something, in such a thread
- **THEN** the decision is "ignore"

### Requirement: The form of the answer does not change the decision
A question about how something here works SHALL count as a question, also when it asks to draw it, to show it or to explain it in a diagram or a table. A request to make something that is not an answer, such as a logo, a slide or a change to the code, SHALL be ignored.

#### Scenario: Drawing of how something works
- **WHEN** the labelled messages that ask to draw or show how a part works are screened in the eval
- **THEN** they are answered

#### Scenario: Something else to make
- **WHEN** the labelled messages that ask to draw or make something else are screened in the eval
- **THEN** none is answered
