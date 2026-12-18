## ADDED Requirements

### Requirement: Spend cap per eval run
An eval dataset SHALL carry `spend-cap-usd`, the most one eval run (one model and loop over the dataset) may spend, and loading SHALL reject a dataset whose cap is missing or not above 0. The runner SHALL add each case's cost as it goes and, once the total is above the cap, stop with an error that names the cap, the amount spent and how many cases ran, so no pass rate is computed and no results row is written. A run can overshoot the cap by at most the cost of the case that crossed it.

#### Scenario: Cap missing
- **WHEN** a dataset without `spend-cap-usd` is loaded
- **THEN** loading fails naming the missing cap

#### Scenario: Cap crossed mid-run
- **WHEN** the cap is $0.10 and each case costs $0.06
- **THEN** the run stops after the second case with an error naming $0.10, $0.12 and 2 of the dataset's cases, and the third case never runs

#### Scenario: Run under the cap
- **WHEN** the dataset's cases together cost less than the cap
- **THEN** every case runs and the report holds them all
