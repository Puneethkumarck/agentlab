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
