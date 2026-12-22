# regulation-evals

## ADDED Requirements

### Requirement: The retrieval report shows what a reranker would change
The retrieval report SHALL show, for each reranking model that was measured, how many of the listed provisions are among the first 5 with it and without it, and the time it adds to a search. It SHALL give the date and the acts of the measurement, since a later run of the report does not measure again, and SHALL lead to the decision that explains the result.

#### Scenario: No model reaches the bar
- **WHEN** no measured model raises the share among the first 5 by at least 5 points
- **THEN** the report says so, and the search returns the merged list as before

#### Scenario: Corpus changed later
- **WHEN** the report is written again after an act is added
- **THEN** the numbers of the measurement stay, with their date, and are not mixed with the new totals
