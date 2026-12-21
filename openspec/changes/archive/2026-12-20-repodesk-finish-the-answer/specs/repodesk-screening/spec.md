## ADDED Requirements

### Requirement: The form of the answer does not change the decision
A question about how something here works SHALL count as a question, also when it asks to draw it, to show it or to explain it in a diagram or a table. A request to make something that is not an answer, such as a logo, a slide or a change to the code, SHALL be ignored.

#### Scenario: Drawing of how something works
- **WHEN** the labelled messages that ask to draw or show how a part works are screened in the eval
- **THEN** they are answered

#### Scenario: Something else to make
- **WHEN** the labelled messages that ask to draw or make something else are screened in the eval
- **THEN** none is answered
