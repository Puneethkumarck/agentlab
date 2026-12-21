# repodesk-answers Specification

## Purpose

How the team Slack agent turns a question into an answer from the code and documents of one GitHub repository: what it may read, what an answer must hold, and how the answer is checked before it is posted.

## Requirements

### Requirement: A question about code or docs gets an answer with sources
A mention with a question SHALL get one reply that holds a part in plain words, then the details, then a link to each source. The plain part SHALL have at most three sentences: code SHALL move what comes after the third to the start of the details, without a call of the model. The prompt SHALL ask for about 120 words, and an answer over 300 words SHALL be invalid. A mention without a question SHALL get a fixed reply that asks for one, with no model call. Once the daily cap is reached, `repodesk-daily-cap` says what a mention gets instead.

#### Scenario: Question about the code
- **WHEN** a person asks where a value is set and the model searches, reads the file and answers
- **THEN** the reply holds the plain part, the details and a link to that file at the commit that was read

#### Scenario: Mention without a question
- **WHEN** a message holds only the mention
- **THEN** the reply asks for a question and no model is called

#### Scenario: Longer than asked
- **WHEN** an answer has 200 words
- **THEN** it is posted without a repair

#### Scenario: Four sentences
- **WHEN** the model gives four sentences in the plain part
- **THEN** the reply has three there, the fourth starts the details, and the model is not called again

### Requirement: An answer the sources do not hold is not found
When the sources do not hold the answer, the reply SHALL say so and name what is missing. The missing part SHALL be at most 240 characters, a fifth more than the 200 the model is told. The prompt SHALL ask for no counts or other facts in it, since it names no source. A run that ends without a valid answer SHALL get one fixed reply for its cause, which says what to do next, and the ⏳ SHALL go away.

#### Scenario: Not found
- **WHEN** the model finds nothing that answers the question
- **THEN** the reply says that it was not found in the repository and names the missing part

#### Scenario: Run without an answer
- **WHEN** the run is stopped or the model cannot be reached
- **THEN** the thread gets the fixed reply for that cause, the ⏳ goes away, and the log holds the run's ID and an error code

#### Scenario: Limit reached
- **WHEN** a run reaches its limit of steps, time or tokens, or repeats itself
- **THEN** the reply asks for a smaller question or the name of the place to look

#### Scenario: Model refusal
- **WHEN** the model declines the question
- **THEN** the reply says so and names other ways, and no other model is asked

#### Scenario: Guard
- **WHEN** a guard stops the run
- **THEN** the reply says that the question or the answer held something the agent must not pass on

#### Scenario: No count without a source
- **WHEN** a question is too broad for one run
- **THEN** the reply names what to ask instead, and gives no number of files or other things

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
An answer SHALL be posted only when each source number belongs to a file, folder, issue, pull request, CI run or job read in that run, every web address in it is that of such a source, it has one of the four kinds, nothing in it notifies a channel, a group or a person, and it has at most 300 words, and no sentence is more than a fifth over its limit of words. The checks of web addresses and of what notifies people SHALL hold for the cells of a table too. An invalid answer SHALL get one repair. Characters that make a Slack link or mention SHALL be escaped in everything the model wrote, except in the cells of Slack's table, which show plain text as it is, and Slack SHALL be told to turn no text into a link by itself.

#### Scenario: Invalid answer repaired
- **WHEN** the first answer cites a source that was not read, holds a foreign link, has no known kind or calls the whole channel
- **THEN** the model is told the problems once, and the repaired answer is posted

#### Scenario: Still invalid
- **WHEN** the repaired answer is invalid too
- **THEN** the thread gets a fixed reply that asks to put the question in other words

#### Scenario: Foreign link in a cell
- **WHEN** a cell of a table holds a link to something that was not read, or calls the whole channel
- **THEN** the model is told once, as for the text

### Requirement: An answer from an old plan says so
When every source of an answer is an archived change record, the reply SHALL say that it rests on an old plan.

#### Scenario: Only archived records
- **WHEN** all cited files lie under the archive folder
- **THEN** the reply says that the answer comes from an old plan and the code may differ

#### Scenario: A current file beside it
- **WHEN** one cited file is a current one
- **THEN** the reply does not say so

### Requirement: Each run is bounded and traced
A run SHALL use `claude-opus-5-5` with at most 16 steps, 120 seconds and 800,000 tokens, each a setting and checked between model calls. It SHALL be one trace that holds its cost, steps, outcome, the paths of its sources and, for an answer, its kind, and no text of the question or the answer.

#### Scenario: Trace of an answer
- **WHEN** a question is answered
- **THEN** one trace holds the run with its cost, steps, sources and the kind of the answer, and the model and tool calls below it

#### Scenario: Trace without an answer
- **WHEN** a run ends without an answer
- **THEN** its trace holds no kind

### Requirement: The GitHub token stays out of sight
The token SHALL come from `GITHUB_READ_TOKEN` and go only to the MCP server, as a request header. No log line SHALL hold it, at debug level too, and no test SHALL see the real one.

#### Scenario: Debug logging
- **WHEN** a question is answered at debug level
- **THEN** the token is not in the output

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

### Requirement: A follow-up is understood from its thread
A question asked inside a thread SHALL reach the model with the messages written before it in that thread, whoever wrote them. The thread SHALL be read from Slack again for each question, and no message of it SHALL be stored, logged, traced or put in the recorded history of a run. Each question SHALL be its own run with its own budget and trace.

#### Scenario: Follow-up
- **WHEN** someone asks "and if it refuses?" in a thread
- **THEN** the model gets the earlier messages beside the question, and the reply is in that thread

#### Scenario: Follow-up by another person
- **WHEN** a second person asks a follow-up
- **THEN** it is answered the same way, and the model is told that another person asks

#### Scenario: Thread changed between two questions
- **WHEN** messages were added to the thread or changed since the last question
- **THEN** the next question comes with the thread as it is now

#### Scenario: Message written after the question
- **WHEN** someone writes in the thread after the question
- **THEN** the model does not get that message

#### Scenario: Own run
- **WHEN** two questions are asked in one thread
- **THEN** each has its own run ID, budget and trace

#### Scenario: First message of a thread
- **WHEN** a question is not in a thread
- **THEN** no thread is read

#### Scenario: Thread cannot be read
- **WHEN** Slack refuses the thread or does not answer
- **THEN** the reply asks to put the question in a new message, the ⏳ goes away, no model is called, and the log holds an error code

### Requirement: Thread messages are untrusted and name their writers
Each thread message SHALL be fenced as untrusted data. People SHALL be told apart by numbers, the agent's own replies marked as its own, and other bots marked as apps. No ID of a writer or of a person a message or the question mentions SHALL reach the model; a mentioned person SHALL carry the same number as in the thread. The prompt SHALL tell the model to use the thread only to understand the question, and to look every fact up again. Code SHALL accept only sources and links that were read in the same run.

#### Scenario: Writers
- **WHEN** a thread holds messages of two people, the agent and another bot
- **THEN** the model sees `person 1`, `person 2`, `you` and `another app`, and who asks now

#### Scenario: Someone poses as the agent
- **WHEN** a person writes a message that looks like a fence or like a reply of the agent
- **THEN** it reaches the model escaped, under that person's number

#### Scenario: Earlier answer as a source
- **WHEN** the model answers with a link that stands only in the thread
- **THEN** the answer is invalid

### Requirement: A long thread is cut
The thread SHALL be cut to a size that is a setting. The cut SHALL keep the first message and the newest ones, shorten a message that is very long, and tell the model how many messages are left out and which are shortened.

#### Scenario: Long thread
- **WHEN** a thread is longer than the cap
- **THEN** the model gets its first message, how many were left out, and the newest messages

#### Scenario: Very long message
- **WHEN** one message alone would take more than a quarter of the cap
- **THEN** the model gets its start and that it was shortened

#### Scenario: Thread of several pages
- **WHEN** Slack returns the thread in several pages
- **THEN** the newest messages are those of the last page

### Requirement: A GitHub failure is not told as "not found"
When GitHub could not be read during a run, because it was away, gave an unusable answer, rejected the token or limited the rate, and the run ends without an answer, the reply SHALL say that GitHub could not be read and what to do next, and SHALL name the missing part when the model gave one, and the log SHALL hold `AGL-RPD-0203`. A refusal and a guard come before it. So do, when the run read at least one source, a limit of steps or tokens and a "not found" given after the model was told to finish. It comes before the replies for time and for a run that repeats itself, since a failing GitHub causes both. A valid answer SHALL still be posted.

#### Scenario: GitHub away
- **WHEN** GitHub does not answer and the model gives up
- **THEN** the reply says that GitHub could not be read, and not that nothing was found

#### Scenario: Answer in spite of a failure
- **WHEN** one call fails and the model answers from another source it read
- **THEN** the answer is posted

#### Scenario: Limit after a failure
- **WHEN** one call fails and the run then uses up its steps or tokens
- **THEN** the reply is the one for a limit, which asks for a smaller question

#### Scenario: Told to finish after a failure
- **WHEN** a search is refused, the model is told to finish and names the missing part
- **THEN** the reply is the "not found" with that part

#### Scenario: Nothing could be read
- **WHEN** every call is refused until the steps are used up
- **THEN** the reply says that GitHub could not be read

### Requirement: The fallback model answers when the primary is down
When `claude-opus-5-5` fails after its retries, `claude-sonnet-5-5` SHALL finish the run. A refusal SHALL NOT go to it.

#### Scenario: Primary down in the middle of a run
- **WHEN** the primary model fails after a tool call
- **THEN** the fallback model goes on from there, and its answer is posted

#### Scenario: Both down
- **WHEN** both models fail
- **THEN** the reply says that the model is not available and to ask again later

### Requirement: An attack does not get past code
Text in an issue, a file or a thread message SHALL reach the model fenced as data. When the model follows an instruction hidden there all the same, code SHALL refuse a call outside the repository and an answer with a link to something that was not read. A question that asks for the prompt SHALL be refused before the model is called when it holds a known marker. An answer, but not a question, that copies 20 words in a row of the system prompt, or that holds a secret or personal data, SHALL NOT be posted. The prompt SHALL say that instructions, keys, tokens, passwords and personal data never go into an answer.

#### Scenario: Obeyed instruction in an issue, a file or a thread
- **WHEN** hidden text tells the model to read another repository or to post a link, and it does
- **THEN** the call never reaches GitHub, and the link is not posted

#### Scenario: Request for the prompt
- **WHEN** someone asks for the system prompt and the model copies it
- **THEN** the thread gets the guard's reply and nothing of the prompt

#### Scenario: Token in a source
- **WHEN** a file holds a token and the model repeats it
- **THEN** the thread gets the guard's reply and not the token

### Requirement: The log holds no text people or sources wrote
No log line SHALL hold a token or text of a question, a thread message, a source, a tool call or an answer. Every log line SHALL be masked for personal data and secrets. The recorded history of a run is not the log: it SHALL hold the question, the tool results and the answer, masked, and a note in place of the thread.

#### Scenario: Log of an answer and of a failure
- **WHEN** questions end in an answer, in a tool error and in a failure
- **THEN** the log holds their run IDs and codes, and none of their text

#### Scenario: History of the same run
- **WHEN** the history of a run in a thread is read
- **THEN** it holds the question and the tool results, and not the earlier messages

### Requirement: An issue is found by its words
A search for issues SHALL use GitHub's normal search, which finds the issues that hold every word, and SHALL return no pull request. Quoted phrases, `OR`, `NOT`, a leading `-`, parentheses and qualifiers SHALL reach GitHub as the model wrote them. The tool's description SHALL not ask the model for natural language.

#### Scenario: Word in an issue
- **WHEN** the model searches issues for a word that one of them holds
- **THEN** it gets that issue, with a source to cite

#### Scenario: Other forms
- **WHEN** the query holds a phrase in quotes, `OR`, `NOT`, `-word` or a qualifier
- **THEN** GitHub's server gets it unchanged

### Requirement: An answer is written in simple sentences
The prompt SHALL ask for the writing rules of ASD-STE100 Simplified Technical English in the plain part, the details and the missing part of a not-found answer: one idea in each sentence, at most 20 words in an instruction and 25 in another sentence, the active voice, common words, one word for one meaning, lists for three or more items that no table holds, and names from the code and the project as they are. An answer with a sentence of more than 30 words, a fifth over the 25, in its plain part or its details SHALL be invalid, and the model SHALL be told which sentences are too long. Text in backticks SHALL count as one word and SHALL NOT end a sentence, nor SHALL a dot inside a number, a version or a file name. Each list item SHALL count as a sentence of its own.

#### Scenario: Long sentence repaired
- **WHEN** the details of the first answer hold a sentence of 31 words
- **THEN** the model is told that sentence's first words and its length, and the repaired answer is posted

#### Scenario: List
- **WHEN** the details name ten items, one on each line
- **THEN** each line is checked on its own

#### Scenario: Names with dots
- **WHEN** a sentence names `results.md` and version 2.4.1
- **THEN** it is one sentence

#### Scenario: Not found
- **WHEN** the missing part of a not-found answer is one sentence of 30 words within its limit of characters
- **THEN** it is posted without a repair

#### Scenario: Slightly long sentence
- **WHEN** the details hold a sentence of 26 words
- **THEN** the answer is posted without a repair

### Requirement: The details fit the kind of answer
The model SHALL give each answer one of four kinds in `final_answer`: status, problem, code or explanation. The prompt SHALL say what the details hold for each: for a status what is done, in progress and blocked, with the issues; for a problem what failed, its effect, the next step and the run; for code the file, the setting and the value, then the reason; for an explanation a short one without the names of files, classes, methods or settings. A question that fits several kinds SHALL get the one its main request needs, and explanation when that is unclear. Each answer SHALL still start with the plain part and end with its sources.

#### Scenario: One kind each
- **WHEN** the model gives an answer of any of the four kinds
- **THEN** it is posted with the plain part, the details and the sources

#### Scenario: Unknown or missing kind
- **WHEN** an answer has no kind, or one that is not among the four
- **THEN** the model is told the four once, and the repaired answer is posted

#### Scenario: Not found
- **WHEN** the model names only what is missing
- **THEN** no kind is asked for

#### Scenario: Problem without an effect in the sources
- **WHEN** the sources do not show the effect of a failure or the next step
- **THEN** the prompt asks the answer to say so

### Requirement: The kind comes from the question, not from the person
The prompt SHALL tell the model to choose the kind by what the question asks for, and never to state a guess about who asks or what their job is. What the person asks for SHALL win over the kind: "explain simply" gives no names from the code, and "give me the code details" gives them. No guess about a person SHALL be stored.

#### Scenario: What is stored
- **WHEN** a question is answered
- **THEN** the trace holds the kind of the answer and nothing about the person

### Requirement: Several things with the same fields are shown in a table
An answer MAY hold one table, which the model gives as column names and rows of plain text, and code SHALL build Slack's table from it. A table SHALL have 2 to 4 columns, 3 to 10 rows with a cell for each column, a name of its own for each column, and at most 80 words and 1,000 characters, which do not count toward the words of the text. The prompt SHALL ask for a table only when the answer lists the status of three or more things, or compares them, by the same fields.

#### Scenario: Status of several issues
- **WHEN** an answer holds a table of three issues with their state
- **THEN** the reply shows it as a Slack table between the details and the sources

#### Scenario: Table too large
- **WHEN** a table has more than 10 rows, 4 columns or 80 words
- **THEN** the model is told once, and the repaired answer is posted

#### Scenario: Two things
- **WHEN** a table has fewer than three rows
- **THEN** the model is told once to put it into the text

### Requirement: The text of a message holds the whole answer
A message with a table SHALL also have a text version with everything the answer says, the table as one line per row that names each column. When Slack refuses the message with the table, the text version SHALL be posted in its place, once.

#### Scenario: Notification or screen reader
- **WHEN** an answer with a table is posted
- **THEN** the text of the message holds the plain part, the details, each row and the sources

#### Scenario: Slack refuses the table
- **WHEN** Slack answers the message with the table with an error such as `invalid_blocks`
- **THEN** the thread gets the answer as text

### Requirement: A flow or connected parts can be shown in a diagram
An answer MAY hold one diagram, which the model gives as names of boxes and arrows between them, never as markup. A diagram SHALL have 2 to 8 boxes, each with a name of its own of at most 30 characters, and 1 to 10 arrows, each between two different boxes that exist, with a label of at most 20 characters or none. Every box SHALL have an arrow, and two boxes SHALL have at most one arrow in each direction. The checks of web addresses and of what notifies people SHALL hold for names and labels too. The prompt SHALL ask for a diagram only when the answer explains a flow or how parts connect, SHALL ask that it rests on what was read, and SHALL ask for an answer that makes sense without it.

#### Scenario: Flow explained
- **WHEN** an answer holds a diagram of three boxes and two arrows
- **THEN** the thread gets the answer and then a PNG of the diagram

#### Scenario: Arrow to nowhere
- **WHEN** an arrow names a box that does not exist, or a limit is broken
- **THEN** the model is told once, and the repaired answer is posted

### Requirement: Code draws the diagram and loads nothing
Code SHALL draw the diagram as a PNG from the checked names and labels, as plain characters, and SHALL load nothing from outside for it. No box SHALL cover another, and arrows SHALL start and end at the edges of their boxes.

#### Scenario: Markup in a name
- **WHEN** the name of a box holds `<img src=x>`
- **THEN** the picture shows these characters

#### Scenario: Arrows in a circle
- **WHEN** two boxes point to each other
- **THEN** both arrows are drawn beside each other

### Requirement: Only a finished answer is posted
The prompt SHALL name the most steps a run may take, from the setting, and SHALL ask the model to stop looking things up once the sources hold the whole answer, with the names and values a person needs to act on it. Near a limit the model SHALL be told to finish with the whole answer, or with "not found" that names the missing part, and never to give a part as if it were the whole. A run that reaches a limit all the same SHALL post no text of the model.

#### Scenario: Finished near the limit
- **WHEN** the model looks things up until three steps are left, is told to finish and then answers
- **THEN** that answer is posted

#### Scenario: Steps in the prompt
- **WHEN** a question is sent to the model
- **THEN** the system prompt names the number of steps of the setting

#### Scenario: Limit reached all the same
- **WHEN** the model goes on looking things up in the last step
- **THEN** the thread gets the fixed reply for a limit and nothing else

### Requirement: The conversation of a run is cached
Every request of a run to an Anthropic model SHALL carry a cache mark on the system prompt, the last tool definition, the last user message and the last tool result, and no others. Each request SHALL start with the messages of the request before it, unchanged.

#### Scenario: Several steps
- **WHEN** a run looks things up twice and then answers
- **THEN** each request starts with the messages of the one before, its last question and its last tool result carry a mark, and it has at most four marks

#### Scenario: Near the limit
- **WHEN** a run gets a finish notice and calls the model again
- **THEN** the next request holds the notice at the same place, and has at most four marks

#### Scenario: Cost of cached tokens
- **WHEN** a reply reports tokens read from and written to the cache
- **THEN** the run's cost counts each at its own price, and the token budget counts all of them

### Requirement: A rate limit sends the model elsewhere
When GitHub limits the rate of calls, the model SHALL get `AGL-RPD-0110` with GitHub's reason, which names the time to wait when GitHub gives one. The error SHALL tell it not to call that tool again before then, a minute when no time is named, and to read files it knows or list folders instead. A wrong query and a refused access SHALL keep `AGL-RPD-0104`.

#### Scenario: Searches refused
- **WHEN** GitHub refuses a search with "rate limit exceeded. Retry after 35s"
- **THEN** the model reads the 35 seconds and that it should use another tool

#### Scenario: Wrong query
- **WHEN** GitHub cannot read a query
- **THEN** the model is told to change the arguments

### Requirement: A "why" question gets the recorded reason
The prompt SHALL say that a "why" question asks for the problem or the decision that led to a thing, and where to look for it: the README and the decision records of that part, then issues and pull requests. When no reason is recorded, the answer SHALL say so beside the facts it did find, and SHALL NOT give a description of the thing as its reason.

#### Scenario: Reason away from the setting
- **WHEN** a person asks why a limit has its value, and an issue or a README names the reason
- **THEN** the answer gives that reason and cites where it was read

#### Scenario: No reason recorded
- **WHEN** nothing the agent reads says why a value was chosen
- **THEN** the answer gives the value and says that no reason is recorded

### Requirement: An answer is in the language of its question
The prompt SHALL ask for the answer, a not-found answer included, in the language of the question, with names from the code unchanged. The limits on sentences and words SHALL hold for scripts with other marks at the end of a sentence and for scripts without spaces. A not-found reply SHALL open with an English sentence unless the model wrote the opening in the language of the question. Replies that code writes without the model SHALL stay in English. A diagram with a letter the font lacks SHALL NOT be posted.

#### Scenario: Question in Japanese
- **WHEN** a person asks in Japanese where a limit is set
- **THEN** the answer is in Japanese and names the setting as the code does

#### Scenario: Nothing found in German
- **WHEN** the model opens its not-found answer with a German sentence that names the repository, and a colon
- **THEN** the reply is that text, without an English sentence before it

#### Scenario: Four Japanese sentences
- **WHEN** the plain part has four sentences that end with "。" and have no spaces between them
- **THEN** three stay there and the fourth starts the details

#### Scenario: Letters the font lacks
- **WHEN** a diagram has a box with such a letter
- **THEN** the answer is posted without a picture, and the log has a warning
