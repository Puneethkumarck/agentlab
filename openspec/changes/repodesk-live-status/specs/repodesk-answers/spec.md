## ADDED Requirements

### Requirement: Live status is answered from issues, pull requests and CI runs
Questions about what waits on a person, what is blocked, what was merged on a day and whether `main` is broken SHALL be answered from GitHub's issues, pull requests and CI runs as they are at that moment, with a link to each one the answer rests on. Pull requests and CI runs of other branches may be read; a branch's code and diffs may not. The model SHALL be told the current date and time in UTC.

#### Scenario: Waiting on a person
- **WHEN** someone asks what waits on a person
- **THEN** the reply names the open issues that do, with links to them

#### Scenario: Merged on a day
- **WHEN** someone asks what was merged on a day
- **THEN** the reply names the pull requests merged that day, with links

#### Scenario: Main is broken
- **WHEN** someone asks whether `main` is broken and its latest run failed
- **THEN** the reply says so and links the run

#### Scenario: Blocked
- **WHEN** someone asks what is blocked
- **THEN** the reply names the open issues that are, with links

### Requirement: A failure without a log is not explained
When GitHub has no log for a failed job, the model SHALL be told that there is none and that the reason cannot be seen, and SHALL be instructed to say so, link the run and not blame the code.

#### Scenario: Job that never started
- **WHEN** someone asks why a run failed and its job has no log
- **THEN** the reply says that the reason cannot be seen and links the run

#### Scenario: Run that failed without a failed job
- **WHEN** a run failed and none of its jobs did
- **THEN** the model is told that the reason cannot be seen

### Requirement: The latest eval scores can be asked for
The prompt SHALL name the workflow and the job whose log ends with the eval's scores, both settings.

#### Scenario: Last night's eval
- **WHEN** someone asks how last night's eval went
- **THEN** the reply gives the scores from the end of that job's log, with a link

### Requirement: Planned work is not told as done
Each issue and pull request the model sees SHALL carry its state, and a pull request whether it was merged. The prompt SHALL say that an open issue, a pull request that was not merged and a plan are not done.

#### Scenario: Closed without a merge
- **WHEN** a pull request was closed without being merged
- **THEN** the model sees that it was not merged

#### Scenario: Decided but not built
- **WHEN** someone asks about a feature that only an open issue describes
- **THEN** the reply says that it is planned and not built, with a link to the issue

## MODIFIED Requirements

### Requirement: GitHub is read through its pinned MCP server, read-only
Docker compose SHALL run GitHub's MCP server pinned by version and digest, in read-only mode, with only the tools on the allowlist, and SHALL give it no token. The model SHALL see exactly: read a file, search code, read, list and search issues, read and search pull requests, list CI runs and the jobs of one, read job logs, and the final answer: ten tools at most. Where a tool offers several methods, the model SHALL see and may use only those on an allowlist. The agent SHALL start and report ready when the server is away.

#### Scenario: Pinned and read-only
- **WHEN** the compose file is checked
- **THEN** the server's image has a version and a digest, its command has the read-only flag and exactly the nine GitHub tools, its environment is empty, and the version is the one the committed tool definitions come from

#### Scenario: Tools the model sees
- **WHEN** a question is sent to the model
- **THEN** the request holds the nine GitHub tools and the final answer, and no parameter for owner, repository, ref or commit

#### Scenario: Server away at start
- **WHEN** the agent starts without the server
- **THEN** it reports ready

### Requirement: Only the configured repository is read, on main
The repository SHALL be a setting. The agent's code SHALL set the repository on every call to the server, and `main` on every call for files and code, whatever the model asks for, and SHALL refuse a call that names another repository, ref or commit without calling the server. No item of another repository SHALL reach the model. A workflow SHALL be named by its file name or ID, and a job's log SHALL be read only for a job listed in that run.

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

#### Scenario: Search for issues elsewhere
- **WHEN** a search for issues or pull requests names another repository, an organisation or a user as its scope
- **THEN** it is refused, and the server is not called

#### Scenario: Job nobody listed
- **WHEN** the model asks for the log of a job that was not listed in the run
- **THEN** it is told to list the jobs first

### Requirement: Tool results are fenced, capped and free of credentials
Every tool result SHALL be fenced as untrusted data and cut at a size that is a setting, and the model SHALL be told when one was cut. A binary file SHALL NOT be passed on. The download addresses GitHub adds to a folder listing SHALL NOT reach the model. A tool failure SHALL come back to the model as an error with a code and what to change.

#### Scenario: Long file
- **WHEN** a file is longer than the cap
- **THEN** the model gets the first part, that it was cut, and the file's full length

#### Scenario: Long list
- **WHEN** a list is longer than the cap
- **THEN** the model gets whole items from its start, the names of those on the page that it does not see, and the total when GitHub gives one

#### Scenario: Long comments
- **WHEN** the comments on a page are longer than the cap together
- **THEN** the model gets every comment, the long ones shortened and marked as such

#### Scenario: Long log
- **WHEN** a job's log is longer than the cap
- **THEN** the model gets its end and that the start was cut

#### Scenario: Missing path
- **WHEN** the path does not exist
- **THEN** the model gets a not-found error, with similar paths when the server names some

#### Scenario: Server fails
- **WHEN** the server cannot be reached after two more tries
- **THEN** the model gets an error that says not to try the same call again

### Requirement: Code checks the answer before it is posted
An answer SHALL be posted only when each source number belongs to a file, folder, issue, pull request, CI run or job read in that run, every web address in it is that of such a source, and nothing in it notifies a channel, a group or a person. An invalid answer SHALL get one repair. Characters that make a Slack link or mention SHALL be escaped in everything the model wrote, and Slack SHALL be told to turn no text into a link by itself.

#### Scenario: Invalid answer repaired
- **WHEN** the first answer cites a source that was not read, holds a foreign link or calls the whole channel
- **THEN** the model is told the problems once, and the repaired answer is posted

#### Scenario: Still invalid
- **WHEN** the repaired answer is invalid too
- **THEN** the thread gets the fixed reply of a run without an answer
