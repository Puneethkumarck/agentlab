## ADDED Requirements

### Requirement: An answer keeps to the jurisdictions asked about
In every variant, the prompt SHALL tell the model to answer only for the jurisdictions a question names, by their name, an act or a term that only one of them has; to answer for each jurisdiction whose acts answer it when the question names none, and to leave out the others without calling them missing; to keep the claims of several jurisdictions apart; and to report a jurisdiction that is asked about, not only mentioned, and whose law is not held as not found, without another jurisdiction's rule. The list of acts that goes with a question SHALL name the jurisdiction of each act.

#### Scenario: The rule in every variant
- **WHEN** a question is asked with each of the four variants
- **THEN** the system prompt holds the rule, and the list of acts names each act's jurisdiction

#### Scenario: Two jurisdictions compared
- **WHEN** a question asks how two jurisdictions treat the same thing, and the model gives a claim for each
- **THEN** one answer holds both claims, each with its own jurisdiction, and the notices of both acts

#### Scenario: Jurisdiction not held
- **WHEN** a question asks about a jurisdiction whose law is not held, and the model names that law as missing but adds a claim from another act
- **THEN** the model gets the error once; when it then gives only what is missing, the outcome is `NOT_FOUND` with that part, and the reply holds no claim and no act

## MODIFIED Requirements

### Requirement: The limit to acts is code's
In every variant, when a question names acts, every lookup SHALL use only them, the model SHALL be told of no other, and no other SHALL be cited. Reading, following from, or looking up a term in another act SHALL be tool error `AGL-REG-0109` without its text. A reference into another held act SHALL be shown as its address only, and a provision of another act that refers here SHALL be neither shown nor counted. Only `look_up_term` SHALL take an act, and it can only narrow the limit.

#### Scenario: The model tries another act
- **WHEN** a question is limited to `lantern` and the model reads a provision of another held act, or adds that act to a search
- **THEN** the read is refused, and the search returns only provisions of `lantern`

#### Scenario: Reference from another act
- **WHEN** a question is limited to `lantern`, a provision of `bell` refers to `lantern:3`, and the model follows the references into it
- **THEN** the result neither shows nor counts the provision of `bell`

#### Scenario: Reference into another act
- **WHEN** a question is limited to `bell`, and the model follows a reference from `bell` into `lantern`
- **THEN** it gets the address without the text

#### Scenario: Term in another act
- **WHEN** a question is limited to `lantern` and the model looks up a term in `bell`
- **THEN** it gets tool error `AGL-REG-0109`

#### Scenario: Limited in every variant
- **WHEN** a question limited to `lantern` is asked with each of the four variants, and the model tries `bell:1` and cites it
- **THEN** it never gets the text of `bell:1`, its list of acts names only `lantern`, and the run ends as `INVALID_ANSWER`
