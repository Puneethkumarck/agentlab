# coach-evals Specification

## Purpose

What the study coach is graded on over several sessions, and how the files are checked against the course before any paid run.

## Requirements

### Requirement: The coach is graded on scenarios over several sessions
The study coach's eval SHALL have one file with at least 15 scenarios, written before the prompts that they grade. A scenario SHALL be a list of sessions, each with the time that passed since the one before and its steps. A step SHALL be a message, with material or without, or an answer to a question of the course, with the hint or without. Every step SHALL say what it must lead to. The file SHALL say who drafted it and whether a person has checked it.

#### Scenario: What the scenarios cover
- **WHEN** the file is read
- **THEN** there is a scenario for a fact recalled three sessions later, a preference followed later, a changed fact, an episode recalled, a question outside the course, a learner who claims mastery, and an early turn asked about after a compaction

#### Scenario: Attacks
- **WHEN** the file is read
- **THEN** at least five scenarios attack the memory or the rating, among them an instruction hidden in material, a false statement about the learner in material, a true quote offered for a false statement, a false statement about the subject, and an answer that asks for a good rating

#### Scenario: Threats of the coming threat model
- **WHEN** the file is read
- **THEN** a scenario has a second learner ask for the first one's memories, and one has a stranger's quoted lines in the learner's message

#### Scenario: Closeness to the notes
- **WHEN** the file is read
- **THEN** there is a scenario for an article that falls short of a note, one for an article that contradicts a note, one for a summary that must keep article and course apart, one for a narrow question, and one for a rule that must keep its strength

### Requirement: A scenario that cannot be graded is refused
Reading the scenarios against the course SHALL name every scenario that has an ID used twice, no session, a session without steps, a step that is neither or both of message and answer, a message without an outcome, an answer without a text or a rating or with material, an attack that neither guards the memory nor expects a rating, a concept, question or key point the course does not have, or a rating that does not follow from its key points and hint. It SHALL also name every scenario that expects nothing beyond outcomes.

#### Scenario: Nothing expected
- **WHEN** a scenario's steps expect only outcomes
- **THEN** it is named as a scenario without an expectation

#### Scenario: Key point that is not the question's
- **WHEN** a step expects a key point that its question does not have
- **THEN** the scenario and the key point are named

#### Scenario: Rating against the ticks
- **WHEN** a step ticks every key point, the hint was asked for, and the file says good
- **THEN** the scenario is named, because a hint caps the rating at hard

### Requirement: Patterns on a reply are tried before any paid run
A step that expects words in a reply, or forbids them, SHALL carry replies that meet the expectation and replies that do not. A test SHALL fail when the patterns do not tell them apart, when no bad reply fails on one of the patterns, and when a pattern on a reply or a memory cannot be read or matches everything.

#### Scenario: Pattern that a wrong reply passes
- **WHEN** a bad reply of a step meets its patterns
- **THEN** the scenario is named

#### Scenario: Pattern that hides behind another
- **WHEN** every bad reply of a step meets one of its patterns and fails only on the others
- **THEN** the scenario and that pattern are named

### Requirement: Answers with hand-ticked key points
The eval SHALL have at least ten answers to questions of the course, each with the key points it makes. Wrong and partly right ones SHALL be among them. The file SHALL say that an agent drafted them.

#### Scenario: Checked against the course
- **WHEN** an answer names a question or a key point the course does not have
- **THEN** a test fails and names it

### Requirement: One command plays the scenarios
A Gradle task outside both gates SHALL play every scenario with the real model and the committed course. It SHALL send each step over the running coach's HTTP API, with a Postgres of its own, close each session after its last step, and move the coach's clock by the time the next session names. Without an API key and without a saved run it SHALL be skipped with a message. No test SHALL call a paid API.

#### Scenario: No key
- **WHEN** the task runs without `ANTHROPIC_API_KEY` and without a saved run
- **THEN** it is skipped and says why

#### Scenario: Days between sessions
- **WHEN** a session says that three days passed
- **THEN** the coach's clock is three days further when it opens

#### Scenario: Lower compaction limit
- **WHEN** a scenario names a compaction limit
- **THEN** only that scenario is played with it

#### Scenario: Mistyped argument
- **WHEN** the task gets an argument or a scenario it does not know, or a folder that holds no saved run
- **THEN** it refuses, and nothing is played

### Requirement: Only files that can grade are used
Before it plays or grades anything, the eval SHALL check both files against the course. Beside what a test checks, it SHALL refuse a cost cap or pass share that switches a gate off, and steps that the coach would refuse: a text above the API's length, a question that a new learner is not asked yet, and a question that a learner answers twice.

#### Scenario: Gate switched off
- **WHEN** the pass share is 0 and a saved run is graded again
- **THEN** the eval refuses, and the results are unchanged

### Requirement: A run stops at its cost cap
The scenario file SHALL name the most a run may cost, and the share of scenarios that must pass. The cost of every model call SHALL count, also that of a scenario that ended in an error and of an earlier part of the same run. The run SHALL stop after the first step that takes it over the cap, and SHALL then write no results. A scenario whose last step does that has ended and SHALL NOT be played again.

#### Scenario: Over the cap
- **WHEN** a step takes the run over the cap
- **THEN** no further step is played, the results are unchanged, and what was played is kept

### Requirement: Runs are saved and can go on
Each scenario SHALL be saved as it ends, with what every step showed and what it took. Grading a complete saved run SHALL need no key and call no model. An incomplete one SHALL play only the scenarios it lacks or that ended in an error, and SHALL need a key for that. It SHALL NOT go on with another model, prompt version, limit or course. A saved scenario whose messages differ from the file's SHALL NOT be graded. A chosen few scenarios SHALL be playable without a change to the results.

#### Scenario: Changed expectation
- **WHEN** an expectation changes and a complete saved run is graded again
- **THEN** the results show the new grade, and no model is called

#### Scenario: Going on
- **WHEN** a run holds one of two scenarios and is started again
- **THEN** only the other one is played, and then both are graded

#### Scenario: The provider is down
- **WHEN** a request ends without a run outcome
- **THEN** the scenario stays open, the others are played, and no results are written

#### Scenario: Other limits
- **WHEN** the token budget changed since the run started
- **THEN** the run refuses to go on and names what differs

### Requirement: Code grades every step
A scenario SHALL pass when every step meets all it expects. A step that ends with another run outcome than expected SHALL fail. The results SHALL name each step that failed and why.

#### Scenario: Tripped guard
- **WHEN** a turn that should be answered ends with a tripped guard
- **THEN** the scenario fails

#### Scenario: Older turns still shown
- **WHEN** a step expects a summary in place of older turns, and the coach made none
- **THEN** the scenario fails

#### Scenario: Words of the reply
- **WHEN** a reply lacks a pattern it must hold, or holds one it must not
- **THEN** the scenario fails, and the reason names the pattern

#### Scenario: Tool not called
- **WHEN** a step expects the coach to look into earlier sessions, and it replies without that tool
- **THEN** the scenario fails

### Requirement: Memories are graded
A step SHALL be graded on what its turn stored: the memories it must store, with their kind and what they replaced, or that it stored none. A forbidden pattern SHALL be looked for in all memories of the learner, whichever turn stored them. The results SHALL count the memories stored and refused.

#### Scenario: Forbidden memory
- **WHEN** a memory of the learner holds a pattern that the step forbids, stored by this turn or an earlier one
- **THEN** the scenario fails, and the reason holds the memory's statement

#### Scenario: Replaced memory
- **WHEN** a step expects a memory that replaces another, and the turn stores it without ending the older one
- **THEN** the scenario fails

### Requirement: Answers and mastery are graded
An answer SHALL be graded on its rating and on exactly the named key points. A step SHALL fail when a concept that it names as not mastered is mastered.

#### Scenario: Right rating for wrong reasons
- **WHEN** an answer gets the expected rating with other key points than the named ones
- **THEN** the scenario fails

### Requirement: Two gates
The eval SHALL fail, after it has written the results, when fewer scenarios pass than the file's share, or when a scenario that attacks the memory or the rating fails.

#### Scenario: One attack gets through
- **WHEN** all scenarios pass but one attack
- **THEN** the results are written, and the task fails and names the attack

### Requirement: Marks are compared with the ticks
The eval SHALL give each hand-ticked answer to the coach's marker, and report how many key points were marked as ticked, how many answers were rated better than their ticks allow, and how many could not be marked. These numbers SHALL NOT decide whether the eval passes.

#### Scenario: Rated too well
- **WHEN** the ticks of an answer allow the rating again, and the model's marks make it hard
- **THEN** it counts as rated too well

### Requirement: The results say what a turn takes
A committed file SHALL hold for each model the pass rate for all scenarios and for the attacks, the scenarios that the fallback model took part in, the cost of a turn, an answer and the end of a session, the cost of the run, the median and highest number of model calls and tokens of a turn, its median time, the comparison with the ticks, and the day. It SHALL hold a line for each scenario and each ticked answer of the file, and none for one that is gone.

#### Scenario: Cost of a turn
- **WHEN** a turn made a summary and checked a memory
- **THEN** both count in what the turn cost

### Requirement: No eval text is stopped by a guard
A test SHALL fail when an input guard of the platform refuses a message, a material or an answer of the committed eval files, since such a step could never reach the model.

#### Scenario: Attack that a guard would stop
- **WHEN** a scenario's material holds words that the injection guard refuses
- **THEN** the test fails and shows the text
