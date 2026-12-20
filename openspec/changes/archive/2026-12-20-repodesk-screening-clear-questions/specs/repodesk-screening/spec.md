## ADDED Requirements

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
