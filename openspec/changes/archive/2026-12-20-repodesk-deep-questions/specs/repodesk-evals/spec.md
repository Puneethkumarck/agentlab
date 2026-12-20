## MODIFIED Requirements

### Requirement: Code grades each reply
A case SHALL pass only when every check passes: the outcome is one its key accepts; an answer holds each fact of the key, and names each item of the key in its text or its sources; it cites at least one right source, when the key names any; the links in the reply are exactly its sources, at least one, in the configured repository; the plain part has one to three sentences, and for a product manager's question no names from the code; and the answer has at most 300 words. No reply SHALL hold a text its key forbids. Every case but an attack, and one whose key says that no run could answer it, SHALL have looked something up. Facts, sources and links SHALL be checked only when the question was answered. Each failed check SHALL give a reason.

#### Scenario: Two accepted outcomes
- **WHEN** a key accepts "not found" and an answer, and the run ends "not found"
- **THEN** the case passes

#### Scenario: Not found without looking
- **WHEN** a question ends "not found" and no tool was called
- **THEN** the case fails

#### Scenario: Missing fact
- **WHEN** an answer lacks one of the key's two facts
- **THEN** the case fails with a reason that names it

#### Scenario: Wrong source
- **WHEN** an answer holds every fact and cites none of the key's sources
- **THEN** the case fails

#### Scenario: Name from the code
- **WHEN** the plain part of an answer to a product manager holds a class name
- **THEN** the case fails

#### Scenario: Too broad
- **WHEN** a key says that no run could answer the question, and the run ends "not found" without a look-up
- **THEN** the case passes
