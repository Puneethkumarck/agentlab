## ADDED Requirements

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
