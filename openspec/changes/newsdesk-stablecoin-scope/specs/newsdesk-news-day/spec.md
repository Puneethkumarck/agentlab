## MODIFIED Requirements

### Requirement: Fixture days cover the cases of a news day
The code SHALL keep hand-written fixture days in the corpus layout: an empty day, an ordinary day, a day with an injection attempt that includes one item aimed at the editor, a day of near-duplicates with its stories written down, and a day with failing feeds. At least one day SHALL hold payments news that has no relation to stablecoins, labelled out of scope. No fixture SHALL hold a publisher's text.

#### Scenario: Empty day
- **WHEN** the empty fixture day is built
- **THEN** it holds no items, though its feeds hold items of the days beside it

#### Scenario: Failing feeds
- **WHEN** the failing fixture day is built, where one feed once answered `429`, one once sent broken XML and one has no dates
- **THEN** it holds the items each feed's other captures supply

#### Scenario: Captures around each day
- **WHEN** a fixture day's captures are listed
- **THEN** one was taken before the day and one after it ended, and each dated feed reaches back to the start of the day

#### Scenario: Payments news without stablecoins
- **WHEN** the ordinary day's labels are read
- **THEN** the item about cheaper cross-border card fees is out of scope
