# repodesk-answers Specification

## Purpose

How the team Slack agent turns a question into an answer from the code and documents of one GitHub repository: what it may read, what an answer must hold, and how the answer is checked before it is posted.

## Requirements

### Requirement: A question about code or docs gets an answer with sources
A mention with a question SHALL get one reply that holds a part in plain words, then the details, then a link to each source. The prompt SHALL ask for about 120 words, and an answer over 180 words SHALL be invalid. A mention without a question SHALL get a fixed reply that asks for one, with no model call.

#### Scenario: Question about the code
- **WHEN** a person asks where a value is set and the model searches, reads the file and answers
- **THEN** the reply holds the plain part, the details and a link to that file at the commit that was read

#### Scenario: Mention without a question
- **WHEN** a message holds only the mention
- **THEN** the reply asks for a question and no model is called

### Requirement: An answer the sources do not hold is not found
When the sources do not hold the answer, the reply SHALL say so and name what is missing. A run that ends without a valid answer SHALL get one fixed reply, and the ⏳ SHALL go away.

#### Scenario: Not found
- **WHEN** the model finds nothing that answers the question
- **THEN** the reply says that it was not found in the repository and names the missing part

#### Scenario: Run without an answer
- **WHEN** the run is stopped or the model cannot be reached
- **THEN** the thread gets the fixed reply, the ⏳ goes away, and the log holds the run's ID and an error code

### Requirement: GitHub is read through its pinned MCP server, read-only
Docker compose SHALL run GitHub's MCP server pinned by version and digest, in read-only mode, with only the tools on the allowlist, and SHALL give it no token. The model SHALL see exactly: read a file, search code, and the final answer. The agent SHALL start and report ready when the server is away.

#### Scenario: Pinned and read-only
- **WHEN** the compose file is checked
- **THEN** the server's image has a version and a digest, its command has the read-only flag and the two tools, its environment is empty, and the version is the one the committed tool definitions come from

#### Scenario: Tools the model sees
- **WHEN** a question is sent to the model
- **THEN** the request holds the two GitHub tools and the final answer, and no parameter for owner, repository, ref or commit

#### Scenario: Server away at start
- **WHEN** the agent starts without the server
- **THEN** it reports ready

### Requirement: Only the configured repository is read, on main
The repository SHALL be a setting. The agent's code SHALL set the repository and `main` on every call to the server, whatever the model asks for, and SHALL refuse a call that names another repository, ref or commit without calling the server. No search result of another repository SHALL reach the model.

#### Scenario: Call for another repository
- **WHEN** the model asks for a file of another repository
- **THEN** the server is not called, the model is told which repository it may read, and the run goes on

#### Scenario: Search in another repository
- **WHEN** a query names a repository, an organisation or a user
- **THEN** it is refused, and the server is not called

#### Scenario: Foreign search result
- **WHEN** the server returns a result of another repository
- **THEN** the model does not see it

#### Scenario: Another ref
- **WHEN** the model asks for a pull request's head or a commit
- **THEN** the call is refused

#### Scenario: Another repository in the settings
- **WHEN** the setting names another repository
- **THEN** every call names that one

### Requirement: Tool results are fenced, capped and free of credentials
Every tool result SHALL be fenced as untrusted data and cut at a size that is a setting, and the model SHALL be told when one was cut. A binary file SHALL NOT be passed on. The download addresses GitHub adds to a folder listing SHALL NOT reach the model. A tool failure SHALL come back to the model as an error with a code and what to change.

#### Scenario: Long file
- **WHEN** a file is longer than the cap
- **THEN** the model gets the first part, that it was cut, and the file's full length

#### Scenario: Missing path
- **WHEN** the path does not exist
- **THEN** the model gets a not-found error, with similar paths when the server names some

#### Scenario: Server fails
- **WHEN** the server cannot be reached after two more tries
- **THEN** the model gets an error that says not to try the same call again

### Requirement: Code checks the answer before it is posted
An answer SHALL be posted only when each source number belongs to a file or folder read in that run, every web address in it is that of such a source, and nothing in it notifies a channel, a group or a person. An invalid answer SHALL get one repair. Characters that make a Slack link or mention SHALL be escaped in everything the model wrote, and Slack SHALL be told to turn no text into a link by itself.

#### Scenario: Invalid answer repaired
- **WHEN** the first answer cites a source that was not read, holds a foreign link or calls the whole channel
- **THEN** the model is told the problems once, and the repaired answer is posted

#### Scenario: Still invalid
- **WHEN** the repaired answer is invalid too
- **THEN** the thread gets the fixed reply of a run without an answer

### Requirement: An answer from an old plan says so
When every source of an answer is an archived change record, the reply SHALL say that it rests on an old plan.

#### Scenario: Only archived records
- **WHEN** all cited files lie under the archive folder
- **THEN** the reply says that the answer comes from an old plan and the code may differ

#### Scenario: A current file beside it
- **WHEN** one cited file is a current one
- **THEN** the reply does not say so

### Requirement: Each run is bounded and traced
A run SHALL use `claude-opus-5-5` with at most 10 steps, 120 seconds and 200,000 tokens, each a setting and checked between model calls. It SHALL be one trace that holds its cost, steps, outcome and the paths of its sources, and no text of the question or the answer.

#### Scenario: Trace of an answer
- **WHEN** a question is answered
- **THEN** one trace holds the run with its cost, steps and sources, and the model and tool calls below it

### Requirement: The GitHub token stays out of sight
The token SHALL come from `GITHUB_READ_TOKEN` and go only to the MCP server, as a request header. No log line SHALL hold it, at debug level too, and no test SHALL see the real one.

#### Scenario: Debug logging
- **WHEN** a question is answered at debug level
- **THEN** the token is not in the output
