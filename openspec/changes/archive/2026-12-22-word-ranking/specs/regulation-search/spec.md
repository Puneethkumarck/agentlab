## ADDED Requirements

### Requirement: Words are weighed
The ranking by words SHALL be BM25 with k1 = 1.2 and b = 0.75: a word SHALL count less with each repetition, more the fewer searched provisions hold it, and less in a provision longer than the average. Any of the searched words SHALL be enough to be ranked. The counts SHALL be taken from the acts that are searched.

#### Scenario: Long provision that repeats a common word
- **WHEN** a caller searches for "interest on tokens", and a long provision says "tokens" many times while a short one says "interest on tokens" once
- **THEN** the short one is first by words

#### Scenario: Same word, different length
- **WHEN** a long and a short provision each hold the searched word once
- **THEN** the short one comes first by words

#### Scenario: Rare word
- **WHEN** two provisions of the same length each hold one searched word, and more provisions hold the first word than the second
- **THEN** the one with the rarer word comes first by words

#### Scenario: One word often, or two words once
- **WHEN** one provision repeats a searched word five times, and another of the same length holds two equally rare searched words once each
- **THEN** the one with both words comes first by words

#### Scenario: Rare in the acts that are searched
- **WHEN** a word is rare in the searched act and common in another
- **THEN** it counts as rare

## MODIFIED Requirements

### Requirement: Results are ranked by meaning and by words
A search SHALL rank 20 provisions by the distance between vectors and 20 by the searched words, in one SQL statement, and SHALL merge them by reciprocal rank with k = 60, ties by address. The embedding model SHALL run inside the agent, without a key. The searched words SHALL be embedded with the model's query prefix, and provisions without it.

#### Scenario: Found both ways
- **WHEN** one provision is first by meaning and by words, and others are found one way only
- **THEN** it comes first, and each result carries the ranks it has

#### Scenario: Same score
- **WHEN** two provisions have the same score
- **THEN** they are ordered by address

#### Scenario: Plain question
- **WHEN** a caller searches MiCA for "Can e-money token holders earn interest?"
- **THEN** a paragraph of Article 50 is among the first five results
