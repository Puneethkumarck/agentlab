## MODIFIED Requirements

### Requirement: Results table
The eval SHALL write one row per model and variant, replacing an earlier row of the same pair: passes as a count such as 6/7, precision, recall, category accuracy, groundedness, cost per digest, median and slowest latency, cache-read and cache-write tokens per digest, the editor's pass rate, rewrites per run, whether the row is complete, and the date. Cost per digest SHALL leave out the judge and runs dropped for a rerun. The editor's pass rate SHALL be the share of the answered days whose returned draft passed, and the rewrites the mean over those days. A number no day has SHALL read `-`. A second table SHALL hold one row per variant, model and day: whether it passed, precision, recall and category accuracy.

#### Scenario: Replaced row
- **WHEN** the table holds a baseline row and the baseline runs again
- **THEN** it holds one baseline row, with the new figures

#### Scenario: No editor
- **WHEN** the baseline's row is written
- **THEN** its editor columns read `-`

#### Scenario: Editor columns
- **WHEN** one of two answered days passed at once and the other did not after two rewrites
- **THEN** the row reads 0.50 and 1.00
