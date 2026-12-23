# newsdesk-digest-messages Specification

## Purpose

Brings the digest of a news day to the news channel in Slack, and keeps a record of every message sent there.

## Requirements

### Requirement: The digest command
In the news channel, `/digest <date>` SHALL be acknowledged before any work with a note that only the person sees, and SHALL then post the digest message of that news day for everyone. Without a date it SHALL take the newest news day that can be asked for among the 4 UTC days before today; the number of days is a setting. The digest SHALL come from the default variant and never be built afresh when it is stored.

#### Scenario: Slow build
- **WHEN** a person asks for a day whose digest takes longer than 3 seconds to build
- **THEN** the command is acknowledged with a note within 3 seconds, and the digest message follows

#### Scenario: Asked twice
- **WHEN** the same day is asked for again
- **THEN** the digest is posted again without a model call

#### Scenario: Not a date
- **WHEN** the text after the command is not a date
- **THEN** the note shows an example, and there is no model call

#### Scenario: Day refused
- **WHEN** the day is not captured
- **THEN** nothing is posted, and the person gets a private reply

#### Scenario: Without a date
- **WHEN** the command has no date and the day before yesterday is the newest that can be asked for
- **THEN** the digest message of that day is posted

#### Scenario: No day to ask for
- **WHEN** the command has no date and none of the 4 days can be asked for
- **THEN** nothing is posted, and a private reply says so

### Requirement: One news channel
The channel SHALL come from a setting alone. The command in any other channel SHALL post nothing and get a private note that names the news channel.

#### Scenario: Another channel
- **WHEN** the command is typed in another channel
- **THEN** the note names the news channel, nothing is posted and there is no model call

### Requirement: The digest message
A digest message SHALL have the news day in its heading and, for each story, its category, topics, summary and a link to each cited feed item, then the number of stories not shown, if any, and the feeds with a gap, if any. A link's text SHALL be the feed's name. A digest with 10 stories SHALL fit in one message: a summary of more than 3,000 escaped characters is cut, and links beyond two sections of 3,000 characters are counted instead.

#### Scenario: Ten long stories
- **WHEN** a digest has 10 stories, each with a summary and links beyond those bounds
- **THEN** one message is posted with at most 50 blocks, none over 3,000 characters

#### Scenario: Stories not shown
- **WHEN** 2 stories did not fit in the digest
- **THEN** the message says so

#### Scenario: Partial day
- **WHEN** the news day is partial
- **THEN** the message names each feed with a gap

### Requirement: Feed text cannot act in Slack
Everything our code did not write SHALL reach Slack escaped, with previews off. Only http and https addresses SHALL be linked, and no character of an address SHALL be able to end the link or change its text.

#### Scenario: Slack's codes in a summary
- **WHEN** a summary holds `<!channel>`, `<@U012AB3CD>` and `<https://evil.example|Read more>`
- **THEN** the request to Slack holds them with `&lt;` and `&gt;` only

#### Scenario: Bar in an address
- **WHEN** a cited address holds `|`
- **THEN** the link's text is still the feed's name

### Requirement: Sent at most once
A digest message SHALL be sent again only when Slack certainly did not take it. After a timeout, a dropped connection or a server error it SHALL NOT be sent again, and the log SHALL say that the outcome is unknown.

#### Scenario: Server error
- **WHEN** Slack answers the message with a server error
- **THEN** Slack gets it once, the record says unknown, and the log names the error code

#### Scenario: Rate limit
- **WHEN** Slack limits the rate and takes the next try
- **THEN** the message is posted once and recorded as sent

### Requirement: Every message is recorded
Before a digest message is sent, a row SHALL be written with the news day, the channel, how it was started, its status, the attempts, the run ID and the time. How it ended, when, and Slack's message ID SHALL be added after. The row SHALL hold no text and nobody's Slack ID.

#### Scenario: Message sent
- **WHEN** a digest message was posted
- **THEN** its row says sent and holds the run ID and Slack's message ID

#### Scenario: Crash while sending
- **WHEN** the news desk starts and finds a row that is still being sent
- **THEN** the row says unknown, and nothing is sent

### Requirement: Slack stays optional
The news desk SHALL connect to Slack only when both of its tokens and the news channel are set. Otherwise the log SHALL name what is missing. Whatever happens with Slack, the HTTP API SHALL answer. No token SHALL appear in the log.

#### Scenario: Channel missing
- **WHEN** both tokens are set and the channel is not
- **THEN** the log names the channel's setting, and no connection is opened

#### Scenario: Wrong token
- **WHEN** Slack refuses the token
- **THEN** the log has an error code and no token, and the HTTP API answers

### Requirement: A day without news
For a news day without news in scope, the digest message SHALL be one line that says so and names the feeds with a gap, if any.

#### Scenario: No news in scope
- **WHEN** a day has no news in scope
- **THEN** one line for everyone says so, and the message is recorded

### Requirement: A private reply for every other ending
When a digest command posts nothing, or it is not certain that it did, the person who typed it SHALL get a private reply that says why and what to do next, and nobody else SHALL be told. The replies SHALL tell apart a day that is not captured, not ready or has too many gaps, a digest that is being built already, an unavailable model, and a run that stopped, was refused or gave an invalid answer. A failed run's reply SHALL name its error code.

#### Scenario: Day refused
- **WHEN** a day is not captured, not ready or has too many gaps
- **THEN** each gets a different private reply, and there is no model call

#### Scenario: Run stopped
- **WHEN** the run ends at a limit, trips a guard, is refused by the model or gives an invalid answer
- **THEN** nothing is posted, and the private reply names the error code and what to do

#### Scenario: Being built already
- **WHEN** the same digest is being built
- **THEN** the private reply says so and asks to try again in a few minutes

### Requirement: Limited requests per day
At most 20 digest commands per UTC day SHALL be taken; the limit is a setting. A command in the news channel with a date or without one SHALL count, whatever comes of it. The next one SHALL get a private reply and start nothing. The count SHALL survive a restart and hold for several instances together.

#### Scenario: Limit reached
- **WHEN** the limit was reached by commands of which some posted nothing
- **THEN** the next one gets a private reply that says when to ask again, and nothing is posted or built

#### Scenario: Next day
- **WHEN** the UTC day after begins
- **THEN** commands are taken again

#### Scenario: Restart
- **WHEN** the news desk restarts after the limit was reached
- **THEN** the next command of that day is still refused

### Requirement: The README tells how a digest reaches Slack
The README's story in pictures SHALL tell how a news day is sent once by itself and how somebody asks for one. It SHALL show why a day can come late and why a message with an unknown outcome is not sent again. Its drawings SHALL come from the generator in `docs/figures`. The root README SHALL name Slack as a way to reach the news desk.

#### Scenario: Yesterday's digest is missing
- **WHEN** a reader wonders why a news day is not in the channel yet
- **THEN** the chapter gives the reasons a day waits, and says how to ask for it

#### Scenario: Message lost
- **WHEN** a reader wonders why a lost message did not come again
- **THEN** the chapter says that it might appear twice, and that anyone can ask for it
