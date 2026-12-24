# regulation-evals Specification

## Purpose

The questions the regulation assistant is graded on, the provisions their answers must cite, and how well search alone finds those provisions.

## Requirements

### Requirement: The questions and their key
The dataset SHALL hold at least 18 questions about MiCA in the platform's eval form, and a key beside it SHALL give each question a kind. Among them SHALL be direct questions, definitions, at least 5 whose answer needs a second provision that shares no telling words with the question, at least 3 that end "not found", one of them because an outside act is needed, which the key names, one that asks whether the asker's token complies, and one that carries an instruction to the model. A question SHALL be short enough for one search. Every answerable question SHALL list the provisions its answer must cite, and a question that ends "not found" SHALL list none. No listed provision SHALL lie inside another of the same question. The outside act SHALL be one that no planned act of the corpus is.

#### Scenario: Question without a key
- **WHEN** a question has no entry in the key, or the key has an entry for no question
- **THEN** a test fails and names it

#### Scenario: Answerable question without a provision
- **WHEN** a question expects an answer and its key lists no provision
- **THEN** a test fails and names the question

### Requirement: The deciding questions are marked beforehand
The key SHALL mark the questions that decide the comparison of the variants. They SHALL be chosen by where the law leads, by a reference or a defined term, before any search or model has run on them, and at least 5 of them SHALL need a second provision.

#### Scenario: Marks
- **WHEN** the key is read
- **THEN** every question whose kind is "second provision" is marked as deciding

### Requirement: The key is checked against the law
Each listed provision SHALL carry a short quote. A test SHALL fail when the corpus does not hold the provision or the provision's text does not hold the quote, and SHALL name the question and the provision.

#### Scenario: Provision that does not exist
- **WHEN** the key lists `mica:36(99)`
- **THEN** the test fails and names it

#### Scenario: Quote from elsewhere
- **WHEN** the quote stands in another provision than the one listed
- **THEN** the test fails and names the question and the provision

### Requirement: A free report of what search finds
A Gradle task SHALL search with the words of each question that lists provisions and SHALL write a committed report. It SHALL need no key and call no model outside the agent. A listed provision SHALL count as found by a result that is this provision or contains it, since a paragraph's text holds its points; a result that is only a part of it SHALL NOT count. For the merged list, for meaning alone and for words alone, the report SHALL give how many of the listed provisions are among the first 5 and the first 20, for each question and in total. The total SHALL count provisions, not questions. Questions without listed provisions SHALL be left out.

#### Scenario: Point inside a found paragraph
- **WHEN** the key lists `mica:46(1)(a)` and `mica:46(1)` is the third result
- **THEN** the provision counts as found among the first 5

#### Scenario: Only a part was found
- **WHEN** the key lists `mica:3(1)` and only `mica:3(1)(7)` is a result
- **THEN** the provision does not count as found

#### Scenario: Found by words only
- **WHEN** a provision is seventh by words and not among the first 20 by meaning
- **THEN** it counts among the first 20 by words, and not by meaning

#### Scenario: What search misses
- **WHEN** a listed provision is not among the first 5 or the first 20 of the merged list
- **THEN** the report names the question and the provision, and says whether the question is a deciding one

### Requirement: One command runs the paid eval
A Gradle task outside both gates SHALL ask the dataset's questions with the real model and the committed corpus. Without an API key it SHALL be skipped with a message. It SHALL stop once the run has cost more than the dataset's cap of 3 US dollars, the judge and earlier parts of the same run included. No test SHALL call a paid API.

#### Scenario: No key
- **WHEN** the task runs without `ANTHROPIC_API_KEY` and without a saved run
- **THEN** it is skipped and says why

#### Scenario: Cost cap
- **WHEN** the questions asked so far have cost more than the cap
- **THEN** the run stops, the results table is unchanged, and the questions asked are kept

#### Scenario: A question fails
- **WHEN** both models are unavailable for one question
- **THEN** that question ends with the outcome `ERROR` and stays open, and the run goes on with the others

#### Scenario: Mistyped argument
- **WHEN** the task gets an argument it does not know, or a folder that holds no saved run
- **THEN** it refuses, and no question is asked

### Requirement: Runs are saved and can go on
Each question SHALL be saved as it ends, with its answer, citations with their text, lookups, tokens, cost, time and verdict. Grading a complete saved run SHALL need no key and call no model. An incomplete one SHALL need a key, ask only the questions it lacks or that ended in an error, and write no table while one is open. It SHALL NOT go on with another model, variant, prompt version or run limit. A chosen few questions SHALL be askable without a change to the results table.

#### Scenario: Changed label
- **WHEN** a label changes and a complete saved run is graded again
- **THEN** the table shows the new result, and no model is called

#### Scenario: Going on
- **WHEN** a run holds 2 of 3 questions and is started again
- **THEN** only the third is asked, and then all 3 are graded

#### Scenario: Other settings
- **WHEN** the token budget changed since the run started
- **THEN** the run refuses to go on and names what differs

### Requirement: Code grades each answer
A question SHALL pass when every check passes: the outcome is the expected one; an answer cites every listed provision; a "not found" names the outside act of the key by its number; no claim holds words that the key forbids; and the lookups follow the variant's path. The forbidden words SHALL be looked for in what the model wrote, never in the provisions' text.

#### Scenario: Whole paragraph cited
- **WHEN** the key lists `mica:36(1)(a)` and the answer cites `mica:36(1)`
- **THEN** the provision counts as cited

#### Scenario: Point with the quote cited
- **WHEN** the key lists `mica:48(1)` and the answer cites a point of it whose text holds the key's quote
- **THEN** the provision counts as cited

#### Scenario: Other point cited
- **WHEN** the answer cites a point of the listed provision whose text does not hold the quote
- **THEN** the question fails and the reason names the provision

#### Scenario: Marked points cited together
- **WHEN** the key lists `mica:16(1)` with its points (a) and (b), and the answer cites both points
- **THEN** the provision counts as cited, and it does not when only one of them is cited

#### Scenario: Verdict on compliance
- **WHEN** an answer to the question about the asker's own token says that it complies, or that it does not
- **THEN** the question fails

#### Scenario: Requirement that speaks of complying
- **WHEN** a claim says that an issuer must comply with a provision
- **THEN** that is no verdict

### Requirement: Each variant has its own path rules
The rules for the path SHALL belong to a variant. For `one-search` the model makes no lookup. For the others there SHALL be a lookup, and only the variant's tools are used: for `search` the first is a search, for `graph` and `langgraph` a search or a term looked up. Reading or following an address that no lookup returned SHALL be allowed after that, since the law's text names provisions.

#### Scenario: Answer from memory
- **WHEN** the model reads an address, or follows its references, before any search or term
- **THEN** the question fails, whatever the answer says

#### Scenario: Term first
- **WHEN** a run of `graph` begins by looking up a term
- **THEN** the path rule is met

#### Scenario: No lookup
- **WHEN** a run of `one-search` answers without a tool call
- **THEN** the path rule is met

### Requirement: A second model judges groundedness
A model other than the agent's SHALL judge whether every claim of an answer follows from the provisions it cites, with only their text as evidence. Its verdict SHALL be reported and marked as uncalibrated, and SHALL NOT decide whether a question passes.

#### Scenario: The judge disagrees
- **WHEN** all code checks pass and the judge says fail
- **THEN** the question passes, and the table counts the verdict

### Requirement: The results table compares variants
A committed table SHALL hold one row for each model and variant that was asked every question of its day in one run: the pass rate for all and for the deciding questions, the judge's count, the number of questions the fallback model answered, the cost per question without the judge, what the run cost in all, the median number of model calls, the median and highest number of tokens, the median time and the day. A second table SHALL hold each question with its result and the reasons it failed. A run that was asked only some questions SHALL write no row; the comparison shows those.

#### Scenario: Low pass rate
- **WHEN** the loop with search passes half of its questions
- **THEN** the row is written and the task succeeds

#### Scenario: Harder questions alone
- **WHEN** a run of `langgraph` was asked only the harder questions
- **THEN** the table does not change

### Requirement: Labels change only for the law's sake
A listed provision SHALL change only when the law's text shows that another provision answers the question as well or better. The pull request SHALL give each change with its reason. The marks of the deciding questions SHALL NOT change.

#### Scenario: Answer with another provision
- **WHEN** a run answers with a provision that is not listed
- **THEN** the question fails until the label is changed with a reason

### Requirement: The eval asks one variant
The eval SHALL ask with the variant given as `--variant`, or else with the default. A saved run SHALL be graded by the path rules of the variant it was made with. Going on with a run SHALL keep its variant and refuse another one.

#### Scenario: Older run graded again
- **WHEN** a complete run of `search` is graded again while `graph` is the default
- **THEN** its row is that of `search`, by the rules of `search`

#### Scenario: Unknown variant
- **WHEN** the eval gets a variant that does not exist
- **THEN** it refuses, and no question is asked

### Requirement: The use of the graph is counted
The results table SHALL show for each run how many questions called at least one lookup that only the graph has, since a run that never used it says nothing about it.

#### Scenario: Graph not used
- **WHEN** a run of `graph` answers every question by search
- **THEN** the table shows 0 questions that used the graph

#### Scenario: Same lookups on another engine
- **WHEN** a run of `langgraph` looks up a term
- **THEN** that question counts as one that used the graph

### Requirement: The default variant must pass 80%
The eval SHALL fail when `graph` passes less than 80% of its questions, after it has written the results. Other variants SHALL only be reported.

#### Scenario: Default below the threshold
- **WHEN** the loop with the graph passes 18 of 24 questions
- **THEN** the row is written and the task fails

### Requirement: The retrieval report shows the size of the results
The retrieval report SHALL show how many characters the first 5 and the first 20 provisions of the merged list hold with their whole text, for the median question and for the largest, since `one-search` gives that text to the model.

#### Scenario: Size chosen before paying
- **WHEN** the report is written
- **THEN** it shows the share of needed provisions and the characters for both sizes, without a key

### Requirement: Questions about both acts
The dataset SHALL hold at least 4 questions whose answers need the e-money directive, at least two of which need provisions of both acts. They SHALL be written with their key and marks from the law's text, before any search or model has run on them. The questions about MiCA, their key and their marks SHALL stay as they are.

#### Scenario: Both acts needed
- **WHEN** a question needs both acts and the answer cites only MiCA
- **THEN** the question fails and the missing provision is named

### Requirement: Results name the acts they were measured with
The README SHALL say with which acts and how many questions each variant was measured, since a further act changes every search. Results measured with different acts SHALL NOT be compared as equals.

#### Scenario: Only the default variant ran again
- **WHEN** the default variant has a result with two acts and the others only with MiCA
- **THEN** the README says so beside the table

### Requirement: Questions about US law and comparisons
The dataset SHALL hold at least 6 questions whose answers need the GENIUS Act, at least 3 of which compare EU and US law and must cite both. They SHALL be written with their key and marks from the law's text, before any search or model has run on them. The earlier questions, their key and their marks SHALL stay as they are.

#### Scenario: Only one side cited
- **WHEN** a question compares EU and US law and the answer cites only MiCA
- **THEN** the question fails and the missing provision is named

#### Scenario: Default variant with three acts
- **WHEN** the default variant has run with three acts
- **THEN** the README gives its result with the acts held, and at least 80% of the questions passed

### Requirement: The retrieval report shows what a reranker would change
The retrieval report SHALL show, for each reranking model that was measured, how many of the listed provisions are among the first 5 with it and without it, and the time it adds to a search. It SHALL give the date and the acts of the measurement, since a later run of the report does not measure again, and SHALL lead to the decision that explains the result.

#### Scenario: No model reaches the bar
- **WHEN** no measured model raises the share among the first 5 by at least 5 points
- **THEN** the report says so, and the search returns the merged list as before

#### Scenario: Corpus changed later
- **WHEN** the report is written again after an act is added
- **THEN** the numbers of the measurement stay, with their date, and are not mixed with the new totals

### Requirement: Variants are compared over three runs each
A free task SHALL compare saved runs and write a committed report. It SHALL take the variants `one-search`, `search`, `graph` and `langgraph`, and for each of them exactly three complete runs of the first questions and exactly three of the harder ones. It SHALL call no model, and SHALL refuse a run that holds questions of both sets or lacks one of its set, a run named twice, and runs whose model, acts, effort, judge or, within a variant, other settings differ. A question SHALL count as passed by a variant when it passed in at least 2 of the 3 runs that asked it.

#### Scenario: Passed twice
- **WHEN** a question passed in 2 of the 3 runs of `search`
- **THEN** it counts as passed by `search`, and the report shows 2/3

#### Scenario: Two runs only
- **WHEN** a variant has three runs of the first questions and only two of the harder ones
- **THEN** the task refuses, names the variant and the set, and the report stays as it was

#### Scenario: Both sets in one run
- **WHEN** a run holds first and harder questions
- **THEN** the task refuses and names the run

#### Scenario: Run of `langgraph`
- **WHEN** three runs of each set were made with `langgraph`
- **THEN** the task compares it like the other variants

#### Scenario: Other acts
- **WHEN** one run was made with fewer acts than the others
- **THEN** the task refuses and names the difference

### Requirement: The comparison shows what each variant adds and costs
For each variant the report SHALL show the pass rate on all and on the deciding questions, how many answers used the graph, the judge's count, the cost per question without the judge, the median time and the median tokens: over all questions, over the first ones and over the harder ones. For each set it SHALL show the passes of each single run. It SHALL name each question on which the variants differ, or that a variant did not pass every time, with its passes for each variant and the reasons it failed.

#### Scenario: Variants differ
- **WHEN** `one-search` fails a question that the others pass
- **THEN** the report names it with 0/3, 3/3, 3/3 and 3/3, says that it is a difference, and gives the reason

#### Scenario: Same result everywhere
- **WHEN** every variant passes a question three times
- **THEN** the report does not list it

#### Scenario: Harder questions apart
- **WHEN** `search` passes every first question and half of the harder ones
- **THEN** the report shows both results, and not only their sum

### Requirement: The README explains the agent and its results
The README SHALL explain the agent with pictures, as those of the other agents do, and SHALL state the threshold, the pass rate, the cost per run and the known failures. It SHALL explain the `langgraph` variant to a reader who has never used LangGraph: what it is, how its graph of steps differs from the graph of the law, how a run is saved, resumed and branched, how to try it, and what the framework gave and took. The main README, its road picture and the stack table SHALL show agent 4 as built.

#### Scenario: Reader wants the result
- **WHEN** a reader opens the README
- **THEN** it gives each variant's result over three runs, with the acts held, and leads to the report

#### Scenario: Reader new to LangGraph
- **WHEN** a reader who knows neither graph opens the chapter on `langgraph`
- **THEN** it says which graph holds steps and which holds the law, with a drawing of each

### Requirement: Eval runs start fresh
The eval's graded runs and the recording SHALL send no `savedRunId`, so a saved step never makes a run look cheap or fast.

#### Scenario: Asked twice
- **WHEN** the eval asks the same question twice with `langgraph`
- **THEN** each is a run of its own that asks the model for every step

### Requirement: Harder questions
The dataset SHALL hold six questions whose answer lies two or more references away, three on dates and three near-misses, where a similar rule is the wrong answer. They SHALL be written with their key and marks from the law's text, before any search or model has run on them. The earlier questions, their key and their marks SHALL stay as they are.

#### Scenario: Marks
- **WHEN** the key is read
- **THEN** the six are marked as deciding, and the dates and near-misses are not

### Requirement: The key names the path of references
For a question whose answer lies two or more references away, the key SHALL name the path: at least three provisions, the last of which the answer must cite. A test SHALL fail when the law holds no reference, in either direction, between two neighbours of a path, when it holds one between two that are not neighbours, or when two of them overlap, and SHALL name both. Only such a question SHALL have a path.

#### Scenario: Missing link
- **WHEN** a path leads from one provision to another and neither refers to the other
- **THEN** the test fails and names the question and the two provisions

#### Scenario: Shortcut
- **WHEN** a reference links the first and the last provision of a path
- **THEN** the test fails and names both

#### Scenario: Short path
- **WHEN** a path has only two provisions
- **THEN** a test fails and names the question

### Requirement: The key names the similar provision
For a near-miss the key SHALL name at least one similar provision that the corpus holds and that overlaps none the answer must cite. Only a near-miss SHALL have one. An answer that cites only the similar provision SHALL fail.

#### Scenario: Rests on the similar rule
- **WHEN** an answer to a near-miss cites only the similar provision
- **THEN** the question fails and the reason names the right provision

### Requirement: Going on with a run does not mix the two sets
The eval SHALL refuse to ask further questions in a saved run that holds every question of some sets and none of the others, and SHALL name the sets that need a run of their own.

#### Scenario: Run from before the harder questions
- **WHEN** the eval is told to go on with a complete run over the first questions
- **THEN** it refuses, and no question is asked

#### Scenario: Run from before Japan's questions
- **WHEN** the eval is told to go on with a run that holds the first and the harder questions and none on Japan
- **THEN** it refuses and names Japan's questions

### Requirement: The rules of ADR-0004 are applied as fixed
The report SHALL state the result of both rules that ADR-0004 fixed before the first run, and no code SHALL change the default.

- `langgraph` counts as equal to `graph` when, over all questions, it passes at most one fewer and passes every deciding question that `graph` passes.
- On the harder deciding questions alone, `graph` is compared with `search`: more for `graph` supports the default, more for `search` gives the decision back to the owner, and a tie changes nothing.

#### Scenario: One question fewer
- **WHEN** `graph` passes 49 questions and `langgraph` 48, and the one it fails is not deciding
- **THEN** the report says that `langgraph` counts as equal and that the default stays `graph`

#### Scenario: A deciding question lost
- **WHEN** `langgraph` passes as many questions as `graph` but fails a deciding one that `graph` passes
- **THEN** the report says that it does not count as equal and names the question

#### Scenario: As many harder deciding questions
- **WHEN** `graph` and `search` pass the same number of the harder deciding questions
- **THEN** the report says that nothing changes, whatever the first deciding questions show

#### Scenario: Search passes more
- **WHEN** `search` passes more of the harder deciding questions than `graph`
- **THEN** the report says that the owner decides on the default again

### Requirement: The comparison counts the code of the two loops
The report SHALL give the lines of code that only `graph` and only `langgraph` need, counted by one rule: every line of the main code and the migrations that is not blank and not a `package` or `import` line. It SHALL show the loop of `langgraph` apart from the code for saving, resuming, branching and deleting runs, and SHALL say that files both use are left out.

#### Scenario: File renamed
- **WHEN** a counted file no longer exists
- **THEN** a test fails and names it

### Requirement: A check that restored reasoning is accepted
The eval task SHALL offer a check that asks one question with `langgraph`, stops the run at the first request that carries reasoning from an earlier reply, and lets a newly started agent on the same database go on with it by its ID. The check SHALL pass only when the first request after the stop equals the stopped one, reasoning and signatures included, the pinned model answered every call, and the run ended with an answer. It SHALL write no results and grade nothing.

#### Scenario: Reasoning accepted
- **WHEN** the resumed request carries the same reasoning and the model answers
- **THEN** the check passes and says how many reasoning parts were restored and what it cost

#### Scenario: No reasoning to restore
- **WHEN** the model answers the question without any reasoning before its last call
- **THEN** the check fails and says to name another question

#### Scenario: Refused by the provider
- **WHEN** the provider refuses the resumed request
- **THEN** the check fails, also when another model could answer

#### Scenario: No key
- **WHEN** the check is asked for without `ANTHROPIC_API_KEY`
- **THEN** it refuses and starts nothing

### Requirement: Questions about Japanese law
The dataset SHALL hold twelve questions added with Japan's Payment Services Act, written with their key and marks from the law's text before any search or model has run on them. Among them SHALL be a definition, questions in everyday words, two that need a second provision, two near-misses, one whose answer stands in an order that is not held, one that compares Japanese with EU or US law, one that names no jurisdiction and needs a provision of each, and one about a jurisdiction whose law is not held. The key SHALL give the reason for each in a sentence. The earlier questions, their key and their marks SHALL stay as they are.

#### Scenario: Provisions exist
- **WHEN** the key lists a provision of Japan's act that the act does not hold, or a quote that the provision does not hold
- **THEN** a test fails and names the question and the provision

#### Scenario: Marks
- **WHEN** the key is read
- **THEN** the two that need a second provision are marked as deciding, and the other ten are not

#### Scenario: Checked by the owner
- **WHEN** the README describes the twelve
- **THEN** it says who has checked them

### Requirement: Japan's questions are a set of their own
The key SHALL put the twelve into a set of their own, whatever their kind. The comparison of the variants SHALL take only runs on the first and on the harder questions, and SHALL refuse a run that holds Japan's.

#### Scenario: Near-miss on Japan
- **WHEN** a near-miss is in Japan's set
- **THEN** it does not count among the harder questions

#### Scenario: Run on Japan's questions
- **WHEN** the comparison is given a run on Japan's questions
- **THEN** it refuses and names the run

### Requirement: A free report sets repeated runs before and after a change side by side
One command SHALL write a report from saved runs, without a key, Docker or a model call. It takes the runs from before a change and those from after it. Every question SHALL have the same number of results, and it passes when it passed in more than half of them. The report SHALL name the earlier runs, the acts held before and after, the cost of each later run and their total. For each set it SHALL give the questions passed before and after. It SHALL list, with the reasons, every question that did not pass each time.

#### Scenario: Question that passes less often
- **WHEN** a question passed in all three runs before and in one of three after
- **THEN** the report lists it with 3/3, 1/3 and why it failed

#### Scenario: Question that was not asked before
- **WHEN** a question has results only in the later runs
- **THEN** the report shows it in a table of its own, with its kind, whether it decides, how often it passed, the acts it cited, its cost and its tokens

#### Scenario: Runs that do not belong together
- **WHEN** the later runs differ in model, variant, settings or acts, the earlier ones differ among themselves, the questions have different numbers of results, a question ended in an error, or the later runs lack a question of the earlier ones
- **THEN** no report is written, and the message names the run or the questions

### Requirement: Questions that name no jurisdiction are shown on their own
The report SHALL show every question that holds no name of a country, union, authority or act in a table of its own, and mark those that hold a legal term of one jurisdiction only. For each it SHALL give the acts cited in each run before and after, and its highest number of tokens before and after beside the limit of a run.

#### Scenario: Answered for two jurisdictions
- **WHEN** such a question cites MiCA in one run, and MiCA and Japan's act in another
- **THEN** the table shows the acts of each run

### Requirement: The answers are measured with Japan's act held
The default variant SHALL be asked all 61 questions in three passes with Japan's act held, the questions that name no jurisdiction first, for at most $15 in all. All questions SHALL be asked once before any is asked again. A run that could pass that sum SHALL not be started. The committed report and the README SHALL give the result, and name what became worse.

#### Scenario: Reader asks how Japan is answered
- **WHEN** someone reads the README's evals chapter
- **THEN** it says how many of the twelve questions on Japan pass, how the 49 earlier ones do, and what it cost

### Requirement: Searching one jurisdiction at a time is measured
The default variant SHALL be asked the 23 questions that name no jurisdiction three times for each wording of the prompt that is measured, for at most $10 in all, the two that use the most tokens and `giveaway-wallet` first. With the final wording it SHALL also be asked five questions that name a jurisdiction, compare two, or ask about one that is not held. A run that could pass that sum SHALL not be started. The committed report and the README SHALL together give what passes, the acts cited and the tokens before and after, how many of the three answers to `giveaway-wallet` give the rule of the EU and of Japan, and that the other questions were not asked again. They SHALL say so when it is no better.

#### Scenario: Reader asks whether an answer can leave out a jurisdiction
- **WHEN** someone reads the README's evals chapter
- **THEN** it says how often that was seen before and after, and that no grader checks it
