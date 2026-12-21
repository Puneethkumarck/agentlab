## ADDED Requirements

### Requirement: A share of zero reads as zero
A panel that shows a share of runs or of calls SHALL show 0% when there were runs or calls and none of the counted kind, and that there were none only when there were none. The axis of a chart of error shares SHALL end at 100%.

#### Scenario: Runs, but none without an answer
- **WHEN** three runs ended and none of them in "not found"
- **THEN** the panel shows 0%

#### Scenario: No errors
- **WHEN** tools were called and none failed
- **THEN** the axis of the tool error chart ends at 100%
