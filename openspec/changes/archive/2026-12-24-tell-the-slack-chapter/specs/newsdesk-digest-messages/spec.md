## ADDED Requirements

### Requirement: The README tells how a digest reaches Slack
The README's story in pictures SHALL tell how a news day is sent once by itself and how somebody asks for one. It SHALL show why a day can come late and why a message with an unknown outcome is not sent again. Its drawings SHALL come from the generator in `docs/figures`. The root README SHALL name Slack as a way to reach the news desk.

#### Scenario: Yesterday's digest is missing
- **WHEN** a reader wonders why a news day is not in the channel yet
- **THEN** the chapter gives the reasons a day waits, and says how to ask for it

#### Scenario: Message lost
- **WHEN** a reader wonders why a lost message did not come again
- **THEN** the chapter says that it might appear twice, and that anyone can ask for it
