## ADDED Requirements

### Requirement: JSON replies are checked decoded
When a model reply's text is a JSON object or array, the output guard SHALL check its decoded string values as well as the raw text, so an escape sequence cannot hide what a guard looks for.

#### Scenario: Escaped personal data in a JSON reply
- **WHEN** a reply's text is JSON whose string holds an email address or phone number written with escapes
- **THEN** the output guard trips

#### Scenario: Clean JSON reply
- **WHEN** a reply's text is JSON with nothing a guard looks for
- **THEN** it passes
