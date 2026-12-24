## ADDED Requirements

### Requirement: A developer sees a change to the page at once
One command SHALL start a development server for the page that passes API calls on to a running agent. A second command SHALL start an agent that needs no key and answers every question its guards let through with the same sample, so that trying the page costs nothing.

#### Scenario: Page of the development server
- **WHEN** a person opens the development server's address and asks a question
- **THEN** the page shows the acts and the answer of the agent the server passes calls on to

#### Scenario: Any question to the free agent
- **WHEN** a person asks the free agent a question that its guards let through
- **THEN** it answers with a claim that cites a provision of the made-up act, and calls no paid model

#### Scenario: Test without a prepared reply
- **WHEN** a component test sends a call that no reply was prepared for
- **THEN** the call reaches no agent, not even one that runs on the same machine

#### Scenario: Free agent that cannot start
- **WHEN** the free agent finds no Docker
- **THEN** it says so and ends with an error

### Requirement: The page's tools are kept up to date
The tool that updates the repository's other dependencies SHALL also update the page's packages, its Node and its pnpm, with pnpm's checksum for each platform.

#### Scenario: New release of pnpm
- **WHEN** a newer pnpm is old enough to be taken
- **THEN** the update names it and its checksum for each platform the build knows

### Requirement: The README shows the page
The assistant's README SHALL show the page with pictures of an answer beside the law, made with the made-up act, and SHALL say how to open it, what a question costs and how to work on it. The main README SHALL name the page.

#### Scenario: Reader who wants to try the page
- **WHEN** a reader follows the README
- **THEN** they can open the page, and know before the first question that it costs money when the agent has a key

#### Scenario: Developer who wants to change the page
- **WHEN** a developer follows the README
- **THEN** the page runs with the free agent, and the front-end standards are one link away
