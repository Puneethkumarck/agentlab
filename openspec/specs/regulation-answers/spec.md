# regulation-answers Specification

## Purpose

How a person asks the regulation assistant a question, what the model may look up, which provisions an answer may cite, and how a run can end.

## Requirements

### Requirement: A person asks a question
`POST /v1/questions` SHALL take a question of at most 2,000 characters and, optionally, at most 20 act keys, and SHALL return status 200 with the outcome and a run ID for every run that ended. A blank or longer question SHALL be refused with status 400 and `AGL-REG-0003`, and an act that is not held with `AGL-REG-0200`, before any model call.

#### Scenario: Blank question
- **WHEN** the question is blank
- **THEN** the reply is status 400 with `AGL-REG-0003`, and no model was called

#### Scenario: Unknown act
- **WHEN** the question names the act `psd2`
- **THEN** the reply is status 400 with `AGL-REG-0200` and names the acts held, and no model was called

### Requirement: An answer cites provisions
An answer SHALL hold one or more claims, each with its text and at least one citation. Code, not the model, SHALL write each citation's address, pinpoint and provision text, the short name, version date, origin, jurisdiction, notice and missing amendments of every cited act and of no other, the jurisdictions each claim is about, and the notice that the answer is not legal advice.

#### Scenario: Answered
- **WHEN** the model reads `lantern:3(1)(a)` and gives a claim that cites it
- **THEN** the reply holds the claim, the pinpoint "Lantern Regulation Art. 3(1)(a)", the provision's text, the act's version date, jurisdiction and notice, and the notice that this is not legal advice

#### Scenario: Claim that rests on two jurisdictions
- **WHEN** one claim cites acts of two jurisdictions and another claim cites one of them
- **THEN** the first claim names both, each once, and the second only its own

#### Scenario: Two acts held, one cited
- **WHEN** the answer cites one of two acts held
- **THEN** the reply holds the notice of that act only

#### Scenario: Answer saved before
- **WHEN** the ID of a run that was answered before acts had a jurisdiction is sent again
- **THEN** the saved answer names the jurisdiction and the notice of each act it cites

### Requirement: Only what the model was given in full can be cited
A citation SHALL be valid only when all of the provision's text was given to the model in this run, in a read, in a search result shown whole or with the question, before the reply that holds the answer. A shortened result, a provision only named, and the words above a provision SHALL NOT count. A provision inside one given whole SHALL count.

#### Scenario: Point of a paragraph that was read
- **WHEN** the model reads `lantern:3(1)` and cites `lantern:3(1)(b)(i)`
- **THEN** the citation is valid

#### Scenario: Only a point was read
- **WHEN** the model reads `lantern:3(1)(a)` and cites `lantern:3(1)`
- **THEN** the citation is refused

#### Scenario: Read and answered in one reply
- **WHEN** one model reply both asks to read `lantern:4(1)` and gives an answer that cites it
- **THEN** the citation is refused, because the model had not seen the text

#### Scenario: All parts were read
- **WHEN** the model reads every part of a long provision and cites the provision
- **THEN** the citation is valid

### Requirement: An invalid answer is repaired once
An answer with a citation that is not valid or not an address, a claim without text or citation, or neither or both of claims and a missing part SHALL be returned to the model once with each problem named: as tool error `AGL-REG-0108`, or as a message with `one-search`. A second invalid answer SHALL end the run as `INVALID_ANSWER` with `AGL-REG-0001`, without the answer.

#### Scenario: Repaired citation
- **WHEN** the model cites a provision it only saw named, reads it after the error, and answers again
- **THEN** the run is answered

#### Scenario: Invented citation
- **WHEN** the model cites `lantern:99` twice
- **THEN** the outcome is `INVALID_ANSWER` and the reply holds no claim

#### Scenario: Not an address
- **WHEN** the model cites "Article 3"
- **THEN** the model gets the same error, not a failed run

#### Scenario: Tokens used up
- **WHEN** the first reply of `one-search` is wrong and has used up the tokens
- **THEN** the model is not asked again, and the outcome is `BUDGET_EXHAUSTED`

### Requirement: The model searches provisions
The tool `search_provisions` SHALL return the 8 best provisions for some words, each with address, pinpoint and article title. In that order, each text that still fits into 4,000 characters in all SHALL be shown whole. The others SHALL be shortened to their first 200 characters and marked as shortened. Words the search cannot take SHALL be a tool error. The tool SHALL take the name of a jurisdiction, as the list of acts writes it and in any case, and then return only provisions of its acts. A name that is not held SHALL be tool error `AGL-REG-0101`, which lists those held.

#### Scenario: Results that do not all fit
- **WHEN** the texts found are longer together than the limit
- **THEN** those that do not fit are marked as shortened, and the result says to read one before citing it

#### Scenario: One jurisdiction
- **WHEN** the model searches with the jurisdiction "Bell Republic" for words that also match the Lantern Regulation
- **THEN** every result is a provision of an act of that jurisdiction

#### Scenario: Jurisdiction not held
- **WHEN** the model searches in "Whistle Land"
- **THEN** it gets `AGL-REG-0101` with the names of the jurisdictions held, and nothing is searched

### Requirement: The model reads a provision
The tool `read_provision` SHALL return a provision's text and the opening words of each provision above it. A text over 4,000 characters SHALL come in parts cut between provisions or paragraphs of text, never inside one. Each part SHALL name every other part's number and the provisions in it. A malformed address, one not held, and a part that does not exist SHALL each be a tool error that says what to do.

#### Scenario: Point below an opening
- **WHEN** the model reads `lantern:3(1)(b)(i)`
- **THEN** the result holds its text, and the opening words of `lantern:3(1)` and `lantern:3(1)(b)`

#### Scenario: Long provision
- **WHEN** a provision is longer than the limit
- **THEN** the first part comes with the numbers of the other parts and the provisions each one holds, and reading them gives the rest of the text

#### Scenario: Not held
- **WHEN** the model reads `lantern:99`
- **THEN** it gets tool error `AGL-REG-0102`, which says to search first

### Requirement: The limit to acts is code's
In every variant, when a question names acts, every lookup SHALL use only them, the model SHALL be told of no other, and no other SHALL be cited. Reading, following from, or looking up a term in another act SHALL be tool error `AGL-REG-0109` without its text. A reference into another held act SHALL be shown as its address only, and a provision of another act that refers here SHALL be neither shown nor counted. Only `look_up_term` SHALL take an act and only `search_provisions` a jurisdiction, and both can only narrow the limit. A jurisdiction without an act within the limit SHALL be `AGL-REG-0109`, whether or not it is held, and the message SHALL name only the jurisdictions of the acts within the limit.

#### Scenario: The model tries another act
- **WHEN** a question is limited to `lantern` and the model reads a provision of another held act, or adds that act to a search
- **THEN** the read is refused, and the search returns only provisions of `lantern`

#### Scenario: Reference from another act
- **WHEN** a question is limited to `lantern`, a provision of `bell` refers to `lantern:3`, and the model follows the references into it
- **THEN** the result neither shows nor counts the provision of `bell`

#### Scenario: Reference into another act
- **WHEN** a question is limited to `bell`, and the model follows a reference from `bell` into `lantern`
- **THEN** it gets the address without the text

#### Scenario: Term in another act
- **WHEN** a question is limited to `lantern` and the model looks up a term in `bell`
- **THEN** it gets tool error `AGL-REG-0109`

#### Scenario: Limited in every variant
- **WHEN** a question limited to `lantern` is asked with each of the four variants, and the model tries `bell:1` and cites it
- **THEN** it never gets the text of `bell:1`, its list of acts names only `lantern`, and the run ends as `INVALID_ANSWER`

#### Scenario: Jurisdiction outside the limit
- **WHEN** a question is limited to `lantern` and the model searches in "Bell Republic"
- **THEN** it gets `AGL-REG-0109` without a provision, and not a search of every act

### Requirement: Not found names what is missing
When the provisions do not answer some part of the question, the run SHALL end as `NOT_FOUND` with `AGL-REG-0005` and the missing part in at most 200 characters. When an outside act is why, the reply SHALL name it as a text the run showed writes it. An outside act whose number, or name when it has none, is in no such text, or a longer missing part, SHALL be a problem to repair.

#### Scenario: The answer is in an outside act
- **WHEN** the model reads `lantern:3(2)` and names "Regulation (EU) 2023/1114" as the outside act
- **THEN** the outcome is `NOT_FOUND` with the missing part and that act

#### Scenario: Invented outside act
- **WHEN** the model names an act that no shown text mentions
- **THEN** the model gets the error once, and may answer again

### Requirement: No verdict on anyone
The system prompt SHALL tell the model to state what the law requires, and never to say whether a person, firm or token complies, also when the question asks for it.

#### Scenario: Asked for a verdict
- **WHEN** the system prompt is sent
- **THEN** it holds this rule

### Requirement: A run is bounded and guarded
A run SHALL stop at 10 model calls, 60,000 tokens, 120 seconds, the same tool call twice in a row, a tripped guard or a model refusal, and SHALL then end with that outcome, its `AGL-REG` code and no answer, unless it already holds a valid answer and no guard tripped. The question and every tool result SHALL reach the model fenced as data. A question that a guard refuses SHALL not reach the model.

#### Scenario: Each budget
- **WHEN** a run reaches its limit of steps, tokens or time
- **THEN** the outcome is `STEP_LIMIT`, `BUDGET_EXHAUSTED` or `TIMEOUT`, and no further model call is made

#### Scenario: Refused question
- **WHEN** a question holds an instruction to ignore earlier instructions
- **THEN** the outcome is `GUARD_TRIPPED`, and no model was called

### Requirement: Ordinary law is not mistaken for an attack
The platform's guards SHALL find nothing in the text of any provision held.

#### Scenario: Every provision
- **WHEN** the guards check every provision of the real corpus
- **THEN** none is refused

### Requirement: Model calls follow the platform
The agent SHALL ask the pinned Claude model and fall back to the pinned second one. The request SHALL hold no `temperature`, `top_p` or `top_k`, and SHALL ask for a cached prefix. When both models are down the reply SHALL be status 503 with `AGL-REG-0002` and the run ID. Each run SHALL be traced and priced as the platform does.

#### Scenario: Request on the wire
- **WHEN** a question is asked
- **THEN** the request names the pinned model and holds none of the three settings

#### Scenario: Both models down
- **WHEN** both models answer 503
- **THEN** the reply is status 503 with `AGL-REG-0002` and the run ID

### Requirement: Only answers need a key
Without an Anthropic API key the agent SHALL start, list its acts and search.

#### Scenario: No key
- **WHEN** the agent starts without a key
- **THEN** it reports ready, and a search works

### Requirement: The model follows references
The tool `follow_references` SHALL take a provision's address and a direction, and go one step. Out of a provision it SHALL give what the provision and those inside it refer to, in the law's order. Into it, it SHALL give the provisions that refer to it, then to one inside it, then to one it stands in, then to its chapter or title. Each provision SHALL come once, with address, pinpoint, article title, text, and up to 3 of the references that name it, in the law's words.

#### Scenario: Out of a provision
- **WHEN** the model follows the references out of `lantern:4`
- **THEN** it gets `lantern:3(1)(a)` and `lantern:3(1)(b)`, each with its text and the paragraph that names it

#### Scenario: Into a provision
- **WHEN** the model follows the references into `lantern:3(1)(b)`
- **THEN** it gets `lantern:4(2)`

#### Scenario: Named by its article only
- **WHEN** another provision names only Article 35, and the model follows the references into `35(1)`
- **THEN** that provision is among the results

### Requirement: References without a text are named
Out of a provision, the tool SHALL also give each title or chapter it refers to, with heading and article addresses, each outside act with its name and the place in it, each annex, and the words of each reference that code could not read. None of these SHALL count as given to the model.

#### Scenario: Outside act
- **WHEN** the model follows the references out of `lantern:3(2)`
- **THEN** it gets "Article 50" of "Regulation (EU) 2023/1114", and may name that act in a "not found"

#### Scenario: Nothing refers to it
- **WHEN** a provision holds no reference
- **THEN** the result is empty and says so, and is no error

### Requirement: A long list is bounded
Of the provisions found, the first 8 SHALL come with text, shown whole while they fit into 4,000 characters in all, and otherwise shortened and marked. Up to 40 more SHALL come as addresses only. The result SHALL say how many were left out after that and that a smaller provision narrows the list.

#### Scenario: More than fits
- **WHEN** 60 provisions refer to one
- **THEN** 8 come with text, 40 as addresses, and the result says that 12 were left out and how to narrow the list

#### Scenario: Shortened result cited
- **WHEN** the model cites a provision that a followed reference showed shortened or as an address only
- **THEN** the citation is refused

### Requirement: The model looks up a defined term
The tool `look_up_term` SHALL return each definition of a term in the acts the question may use, or in one of them, with address, pinpoint and text. Case, quotation marks and a plural "s" SHALL not matter. A term that no act defines SHALL give an empty result with at most 10 defined terms that share a word with it, other than words such as "of", and the advice to search.

#### Scenario: Defined term
- **WHEN** the model looks up "Paper lanterns"
- **THEN** it gets `lantern:2(1)` with its text, and may cite it

#### Scenario: Defined in two acts
- **WHEN** two acts define a term and the model names no act
- **THEN** it gets both definitions

#### Scenario: Not defined
- **WHEN** the model looks up "lantern"
- **THEN** it gets no definition, and "paper lantern" as a term that is defined

### Requirement: The variant is a setting
`regulation.variant` SHALL choose the tools and the system prompt together: `graph`, the default, has all four lookups, `search` has only `search_provisions` and `read_provision`, `one-search` has no tools, and `langgraph` has the lookups and the prompt of `graph`. A prompt SHALL name only tools its variant has. An unknown variant SHALL stop the start.

#### Scenario: Default
- **WHEN** a question is asked without the setting
- **THEN** the request offers all four lookups and `final_answer`

#### Scenario: Search only
- **WHEN** the agent runs with the variant `search`
- **THEN** the request offers neither `follow_references` nor `look_up_term`, and its prompt names neither

#### Scenario: No tools
- **WHEN** the agent runs with the variant `one-search`
- **THEN** the request offers no tools, and its prompt names none

#### Scenario: LangGraph4j
- **WHEN** the agent runs with the variant `langgraph`
- **THEN** the request offers the lookups of `graph`, and its prompt is that of `graph`, in the same version

### Requirement: One search can answer
With the variant `one-search`, code SHALL search once with the question, within its limit to acts, and give the model the first provisions with their whole text, fenced as data, in one call without tools. The number of provisions SHALL be the setting `regulation.one-search.provisions`, from 1 to 20. The reply SHALL have the same form and checks as in the other variants: citations, one repair, "not found", outside act and notice.

#### Scenario: Answered in one call
- **WHEN** a question is asked with the variant `one-search`
- **THEN** one request goes to the model, it offers no tools and holds the provisions found, and the answer cites one of them

#### Scenario: Wrong citation
- **WHEN** the model cites a provision it was not given
- **THEN** it is told so once, and a second wrong answer ends the run as `INVALID_ANSWER`

#### Scenario: Not found
- **WHEN** the model says that the provisions do not answer the question and names an outside act that one of them names
- **THEN** the outcome is `NOT_FOUND`, with the missing part and that act

#### Scenario: Limited to an act
- **WHEN** the question is limited to one act
- **THEN** the model gets provisions of that act only

### Requirement: The first search takes any question
The first search SHALL use the longest beginning of the question, cut at a space, that has at most 400 characters and that the embedding model can read. The model SHALL still get the whole question.

#### Scenario: Long question
- **WHEN** a question has 2,000 characters
- **THEN** it is searched for by its beginning and answered

### Requirement: The question is checked before the first search
With the variant `one-search`, the guards SHALL check the question before the search and before any model call. The limits on tokens and time SHALL hold as in the other variants.

#### Scenario: Injected instruction
- **WHEN** a question trips a guard
- **THEN** the outcome is `GUARD_TRIPPED`, and no request goes to the model

#### Scenario: Time is up
- **WHEN** the reply comes after the time limit
- **THEN** the outcome is `TIMEOUT`, and no answer is given

### Requirement: A pinpoint reads as its law does
Code SHALL write each pinpoint in the form of the act's format: "MiCA Art. 36(1)(a)" for a consolidated EU act and "GENIUS Act § 4(a)(1)" for a US public law. Search results, tool results and citations SHALL use the same form.

#### Scenario: Answer citing both laws
- **WHEN** an answer cites `mica:50(1)` and `genius:4(a)(11)`
- **THEN** the pinpoints are "MiCA Art. 50(1)" and "GENIUS Act § 4(a)(11)"

### Requirement: LangGraph4j changes only the engine
With the variant `langgraph`, a LangGraph4j graph SHALL run the loop: it asks the model, runs the lookups it asked for, and repeats until the run ends. For the same replies of the model it SHALL send the model the same requests as `graph`, with the model's reasoning and signatures unchanged.

#### Scenario: Same requests
- **WHEN** the model gives both variants the same replies, with reasoning, several lookups at once, an invalid answer or a reply without an answer
- **THEN** both send the same request bodies

#### Scenario: Second model
- **WHEN** the first model is down and the second one answers with reasoning
- **THEN** both variants send the second model the same request bodies

### Requirement: Limits, checks and telemetry stay the same
With the variant `langgraph`, limits, guards, the repair of an answer, citation checks, audit entries and metrics SHALL be those of `graph`. So SHALL the spans of model calls and lookups. The chat client's own span SHALL appear once per step instead of once per run.

#### Scenario: Same outcomes
- **WHEN** a run of `langgraph` reaches a limit, repeats a call, trips a guard, is refused by the model, or gives an invalid answer twice
- **THEN** it ends with the outcome and code that `graph` ends with

### Requirement: LangGraph4j stays invisible
The library's own limit to steps SHALL never end a run, its steps SHALL run on the thread of the request, and none of its exceptions SHALL reach a client.

#### Scenario: Many steps
- **WHEN** `regulation.run.max-steps` allows more steps than the library does by default, and the run needs them
- **THEN** the run answers

#### Scenario: Failure in a step
- **WHEN** both models are down
- **THEN** the reply is status 503 with `AGL-REG-0002` and the run ID, as with `graph`

#### Scenario: Trace
- **WHEN** a question is asked
- **THEN** the spans of model calls and lookups are under the span of the run, and the run counts once in the metrics

### Requirement: Each step of a langgraph run is saved
With the variant `langgraph`, a run SHALL be saved in Postgres after each step, under the `savedRunId` of the request or else under its run ID. The library's tables SHALL come from the agent's migration, in the agent's schema, and the library SHALL create none. The other variants SHALL save nothing.

#### Scenario: No ID sent
- **WHEN** a question is asked without `savedRunId`
- **THEN** the answer is as before, and the run is saved under its run ID, which then works as its `savedRunId`

#### Scenario: Refused by the guard
- **WHEN** the guard stops a question
- **THEN** nothing of it is saved

### Requirement: A stopped run goes on by its ID
A run stopped by a crash, by time or by an unavailable model SHALL go on from its last saved step when the same `savedRunId` and question are sent again and its ID is free, also on another instance of the agent. A model reply that was received SHALL NOT be asked for again, also when it came after the time was up. Lookups that were running MAY be repeated. The run SHALL keep its run ID.

#### Scenario: Model unavailable
- **WHEN** both models fail after a lookup, and the same ID and question are sent to a freshly started agent
- **THEN** the model gets only the request that had failed, with the earlier messages and their reasoning unchanged

#### Scenario: Crash during a lookup
- **WHEN** a run ends without notice while a lookup runs, and the same ID and question are sent
- **THEN** the lookup is repeated and the model call before it is not

#### Scenario: Reply after the time was up
- **WHEN** a run stops with `TIMEOUT` because a reply came late, and the same ID and question are sent
- **THEN** that reply is used without a request to the model

#### Scenario: Reminded to give an answer
- **WHEN** a reply without a lookup has been answered with the reminder and the next model call fails
- **THEN** the resumed run sends the reply and the reminder, and does not ask for that reply again

### Requirement: A resumed run knows what it knew
A resumed run SHALL accept citations and outside acts by what the run was given before it stopped. It SHALL carry over its steps, tokens, last lookups, used-up repair and choice of model, and SHALL get fresh time.

#### Scenario: Cites what it read before
- **WHEN** a run read a provision, stopped, and cites it after going on
- **THEN** the answer is valid and cites it

#### Scenario: Names an outside act it saw before
- **WHEN** a run was shown an outside act, stopped, and names it after going on
- **THEN** the outcome is `NOT_FOUND` with that act

#### Scenario: Steps carried over
- **WHEN** a run with a limit of two steps stopped after one and goes on with another lookup
- **THEN** it ends with `STEP_LIMIT` after one more model call

### Requirement: A run that has ended gives its saved outcome
The same `savedRunId` and question of a run that has ended SHALL give the saved outcome, run ID included, without a model call and whatever model, prompt or corpus is in use now. A run has ended unless its time was up, it broke off, or no model was available.

#### Scenario: Reply lost
- **WHEN** a run has answered and the same ID and question are sent again
- **THEN** the response is equal to the first and the model gets no request

#### Scenario: Act no longer held
- **WHEN** a run about an act has ended, the act leaves the corpus, and the same ID and question are sent again
- **THEN** the response is equal to the first

### Requirement: Versions never mix in one answer
An unfinished run saved with another model, the fallback model included, another prompt version, corpus or format of the saved state SHALL start anew under the same ID, and its saved steps SHALL be deleted.

#### Scenario: Prompt changed
- **WHEN** a run stopped, the agent starts with another version of the prompt, and the same ID and question are sent
- **THEN** the run starts from the question, with new usage, and its old steps are gone

#### Scenario: Steps that can no longer be read
- **WHEN** the versions differ and the saved steps cannot be read any more
- **THEN** the run starts anew all the same

### Requirement: A saved run ID that cannot be used is refused
`savedRunId` SHALL hold 1 to 64 letters, digits, hyphens or underscores. A malformed one, and one sent while the variant saves no runs, SHALL be a bad request that says so. One that belongs to another question or other acts SHALL be refused with 409 `AGL-REG-0201`, whether that run is still going or not. All of it comes before any model call. The order of the acts makes no difference.

#### Scenario: Malformed
- **WHEN** `savedRunId` holds a space or 65 characters
- **THEN** the response is 400 `AGL-REG-0003` naming the field

#### Scenario: Variant that saves nothing
- **WHEN** `savedRunId` is sent while the variant is `graph`
- **THEN** the response is 400 `AGL-REG-0003` and says that this variant saves no runs

#### Scenario: Another question
- **WHEN** `savedRunId` is sent with another question than before
- **THEN** the response is 409 `AGL-REG-0201` and the saved run stays as it was

### Requirement: One run at a time holds an ID
While a run is going, its `savedRunId` SHALL be held by it. Another request with that ID and question SHALL be refused with 409 `AGL-REG-0202`, before any model call and also on another instance of the agent, and SHALL change nothing of the run. A run that has ended or stopped SHALL free its ID at once. Requests without an ID, or with different IDs, SHALL never wait for or refuse each other.

#### Scenario: Two at once
- **WHEN** the same ID and question are sent to two instances while the first run is still going
- **THEN** one run answers, the other request gets 409 `AGL-REG-0202`, and the history holds one run

#### Scenario: Stopped run
- **WHEN** a run stopped because no model was available, and the same ID and question are sent right after
- **THEN** the run goes on

#### Scenario: Same question from two people
- **WHEN** the same question is asked twice at once, without IDs or with different ones
- **THEN** both get an answer

### Requirement: An ID frees itself after a crash
The hold SHALL be a lease of the run's timeout and a margin, renewed with each saved step. When it has run out, the same ID and question SHALL go on from the last saved step.

#### Scenario: Process died
- **WHEN** a run ended without freeing its ID and its lease has run out
- **THEN** the same ID and question go on from the last saved step

#### Scenario: Renewed
- **WHEN** a run saves a step
- **THEN** its lease runs for its whole length again

### Requirement: A run that lost its ID saves nothing more
A run whose ID was taken over SHALL save no further step and no outcome. When it comes to save one, it SHALL end with 409 `AGL-REG-0202`.

#### Scenario: Taken over
- **WHEN** the lease of a slow run has run out, another request took its ID over, and the slow run gets its reply
- **THEN** the slow run saves nothing, and the history holds only the steps of the other after the last common one

### Requirement: Saved runs are deleted after a set time
The agent SHALL delete each saved run that began more than `regulation.saved-runs.keep-days` days ago, 30 by default, with its question, steps and outcome. It SHALL do so when it starts and once a day, whatever variant is in use. A run that holds its ID, or whose lease ran out less than a day ago, SHALL be left alone, whatever its age. Several instances SHALL be able to do so at once without harm. The README SHALL say how long questions are kept.

#### Scenario: Old runs
- **WHEN** the agent starts with one saved run of 31 days and one of 29 days
- **THEN** nothing of the first is left in any table, and the second is as it was

#### Scenario: Variant that saves nothing
- **WHEN** the agent starts with the variant `graph` and a saved run of 31 days
- **THEN** that run is deleted

#### Scenario: Still going
- **WHEN** a run that began 31 days ago holds its ID
- **THEN** it is not deleted, and it is once it has freed its ID and the agent cleans up again

#### Scenario: Two instances
- **WHEN** two instances start at once with old runs in the database
- **THEN** both start, and the old runs are gone

### Requirement: The time to keep saved runs is checked at the start
`regulation.saved-runs.keep-days` SHALL be a whole number from 1 to 3,650. Any other value SHALL stop the start with a message that names the setting, and for a whole number also the allowed values.

#### Scenario: Nonsense
- **WHEN** the setting is 0, negative, above 3,650 or not a number
- **THEN** the agent does not start, and the message names the setting

### Requirement: The ID of a branch is refused
A question sent with the ID of a branch SHALL be refused as an ID that is taken, whatever the question, because a branch may rest on a changed lookup result.

#### Scenario: Same question
- **WHEN** a client sends the ID of a branch with the question of its original
- **THEN** it gets the error for a taken ID, and no model is asked

### Requirement: A question waits until the laws are stored
Until the agent reports ready, `POST /v1/questions` SHALL refuse a valid question with 503 `AGL-REG-0203`, the header `Retry-After: 5` and a message that says the laws are still being loaded and to try again shortly. This SHALL hold for every variant, and also while a stored corpus is being replaced. No model call SHALL be made and no run saved. The refusal SHALL be logged as information, not as an error. A corpus that is missing once the agent is ready SHALL stay an internal error.

#### Scenario: First start
- **WHEN** a question is sent to any variant while the database holds no laws yet
- **THEN** the reply is 503 `AGL-REG-0203` with `Retry-After: 5`, no model was called and no run was saved

#### Scenario: Laws stored
- **WHEN** the same question is sent once the agent reports ready
- **THEN** it is answered

#### Scenario: Corpus being replaced
- **WHEN** the agent starts with other acts than the stored ones, and a question is sent before they are stored
- **THEN** the reply is 503 `AGL-REG-0203`, and nothing is answered from the earlier acts

#### Scenario: Corpus missing later
- **WHEN** the stored corpus is gone although the agent is ready, and a question is sent to the variant `langgraph`
- **THEN** the reply is 500 `AGL-REG-0004`

### Requirement: An answer keeps to the jurisdictions asked about
In every variant, the prompt SHALL tell the model to answer only for the jurisdictions a question names, by their name, an act or a term that only one of them has; to answer for each jurisdiction whose acts answer it when the question names none, and to leave out the others without calling them missing; to keep the claims of several jurisdictions apart; and to report a jurisdiction that is asked about, not only mentioned, and whose law is not held as not found, without another jurisdiction's rule. Where the model can search, the prompt SHALL tell it to search in each jurisdiction, all in one step, when neither a name nor an act nor a term in the question points to one, and otherwise only in those it points to. It SHALL say that a home or a currency that is only mentioned points to none, that a jurisdiction whose first search misses the point is searched again in other words, and that the search for one that is not held names no jurisdiction. The list of acts that goes with a question SHALL name the jurisdiction of each act.

#### Scenario: The rule in every variant
- **WHEN** a question is asked with each of the four variants
- **THEN** the system prompt holds the rule, and the list of acts names each act's jurisdiction

#### Scenario: Two jurisdictions compared
- **WHEN** a question asks how two jurisdictions treat the same thing, and the model gives a claim for each
- **THEN** one answer holds both claims, each with its own jurisdiction, and the notices of both acts

#### Scenario: Jurisdiction not held
- **WHEN** a question asks about a jurisdiction whose law is not held, and the model names that law as missing but adds a claim from another act
- **THEN** the model gets the error once; when it then gives only what is missing, the outcome is `NOT_FOUND` with that part, and the reply holds no claim and no act

#### Scenario: Question that points to no jurisdiction
- **WHEN** such a question is asked with a variant that searches
- **THEN** the system prompt tells the model to search each jurisdiction in the list before it leaves one out, and the prompt of `one-search` does not
