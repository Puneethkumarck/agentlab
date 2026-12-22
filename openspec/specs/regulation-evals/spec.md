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
A committed table SHALL hold one row for each model and variant: the pass rate for all and for the deciding questions, the judge's count, the number of questions the fallback model answered, the cost per question without the judge, what the run cost in all, the median number of model calls, the median and highest number of tokens, the median time and the day. A second table SHALL hold each question with its result and the reasons it failed.

#### Scenario: Low pass rate
- **WHEN** the loop with search passes half of its questions
- **THEN** the row is written and the task succeeds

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
A free task SHALL compare saved runs and write a committed report. It SHALL take exactly three complete runs of each of the variants `one-search`, `search` and `graph`, SHALL call no model, and SHALL refuse runs of another variant, runs that lack a question, a run named twice, and runs whose model, acts, effort, judge or, within a variant, other settings differ. A question SHALL count as passed by a variant when it passed in at least 2 of its 3 runs.

#### Scenario: Passed twice
- **WHEN** a question passed in 2 of the 3 runs of `search`
- **THEN** it counts as passed by `search`, and the report shows 2/3

#### Scenario: Two runs only
- **WHEN** a variant has only two runs
- **THEN** the task refuses, names the variant, and the report stays as it was

#### Scenario: Other acts
- **WHEN** one run was made with fewer acts than the others
- **THEN** the task refuses and names the difference

#### Scenario: Run of `langgraph`
- **WHEN** one of the runs was made with `langgraph`
- **THEN** the task refuses, names the variant, and the report stays as it was

### Requirement: The comparison shows what each variant adds and costs
For each variant the report SHALL show the pass rate on all and on the deciding questions, the passes of each single run, how many answers used the graph, the judge's count, the cost per question without the judge, the median time and the median tokens over all three runs. It SHALL name each question on which the variants differ, or that a variant did not pass every time, with its passes for each variant and the reasons it failed.

#### Scenario: Variants differ
- **WHEN** `one-search` fails a question that the others pass
- **THEN** the report names it with 0/3, 3/3 and 3/3, says that it is a difference, and gives the reason

#### Scenario: Same result everywhere
- **WHEN** every variant passes a question three times
- **THEN** the report does not list it

### Requirement: The rule for the default is applied as fixed
The report SHALL say whether `graph` passed more deciding questions than `search`, which is the rule fixed before the first run. When it did not, the report SHALL say that the owner decides on the default, and no code SHALL change it.

#### Scenario: As many deciding questions
- **WHEN** `graph` and `search` both pass 11 of 11 deciding questions
- **THEN** the report says that the graph is not better and that the owner decides

#### Scenario: More deciding questions
- **WHEN** `graph` passes more deciding questions than `search`
- **THEN** the report says that `graph` stays the default

### Requirement: The README explains the agent and its results
The README SHALL explain the agent with pictures, as those of the other agents do, and SHALL state the threshold, the pass rate, the cost per run and the known failures. The main README, its road picture and the stack table SHALL show agent 4 as built.

#### Scenario: Reader wants the result
- **WHEN** a reader opens the README
- **THEN** it gives each variant's result over three runs, with the acts held, and leads to the report

### Requirement: Eval runs start fresh
The eval and the recording SHALL send no `savedRunId`, so a saved step never makes a run look cheap or fast.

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
