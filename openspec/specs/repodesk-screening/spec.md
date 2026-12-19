# repodesk-screening Specification

## Purpose

How the team Slack agent decides, for a message that does not mention it, whether to answer or to stay silent.

## Requirements

### Requirement: A question is answered without a mention
The agent SHALL screen every new message a person writes in its channels. When the decision is "answer", it SHALL add ⏳ and reply in the thread as for a mention. When it is "offer" or "ignore", nothing SHALL appear in the channel.

#### Scenario: Question the repository can answer
- **WHEN** a message is screened and the decision is "answer"
- **THEN** the message gets ⏳, one reply in its thread, and the ⏳ goes

#### Scenario: Anything else
- **WHEN** the decision is "ignore" or "offer"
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
When the agent joins a channel, it SHALL post one line that names the repository it answers from and says that it reads every message, or, when nothing is screened, that it wants to be mentioned. It SHALL NOT answer messages from before it joined, and read one only as part of a thread in which someone writes after that. When someone else joins, it SHALL post nothing.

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
