## MODIFIED Requirements

### Requirement: The model searches provisions
The tool `search_provisions` SHALL return the 8 best provisions for some words, each with address, pinpoint and article title. In that order, each text that still fits into 4,000 characters in all SHALL be shown whole. The others SHALL be shortened to their first 200 characters and marked as shortened. Words the search cannot take SHALL be a tool error. The tool SHALL take the name of a jurisdiction, as the list of acts writes it and in any case, and then return only provisions of its acts. A name that is not held SHALL be tool error `AGL-REG-0101`, which lists those held.

#### Scenario: Results that do not all fit
- **WHEN** the texts found are longer together than the limit
- **THEN** those that do not fit are marked as shortened, and the result says to read one before citing it

#### Scenario: One jurisdiction
- **WHEN** the model searches with the jurisdiction "Bell Republic" for words that also match the Lantern Regulation
- **THEN** every result is a provision of an act of that jurisdiction

#### Scenario: Jurisdiction not held
- **WHEN** the model searches in "Whistle Land"
- **THEN** it gets `AGL-REG-0101` with the names of the jurisdictions held, and nothing is searched

### Requirement: The limit to acts is code's
In every variant, when a question names acts, every lookup SHALL use only them, the model SHALL be told of no other, and no other SHALL be cited. Reading, following from, or looking up a term in another act SHALL be tool error `AGL-REG-0109` without its text. A reference into another held act SHALL be shown as its address only, and a provision of another act that refers here SHALL be neither shown nor counted. Only `look_up_term` SHALL take an act and only `search_provisions` a jurisdiction, and both can only narrow the limit. A jurisdiction without an act within the limit SHALL be `AGL-REG-0109`, whether or not it is held, and the message SHALL name only the jurisdictions of the acts within the limit.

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

#### Scenario: Jurisdiction outside the limit
- **WHEN** a question is limited to `lantern` and the model searches in "Bell Republic"
- **THEN** it gets `AGL-REG-0109` without a provision, and not a search of every act

### Requirement: An answer keeps to the jurisdictions asked about
In every variant, the prompt SHALL tell the model to answer only for the jurisdictions a question names, by their name, an act or a term that only one of them has; to answer for each jurisdiction whose acts answer it when the question names none, and to leave out the others without calling them missing; to keep the claims of several jurisdictions apart; and to report a jurisdiction that is asked about, not only mentioned, and whose law is not held as not found, without another jurisdiction's rule. Where the model can search, the prompt SHALL tell it to search in each jurisdiction, all in one step, when neither a name nor an act nor a term in the question points to one, and otherwise only in those it points to. It SHALL say that a home or a currency that is only mentioned points to none, that a jurisdiction whose first search misses the point is searched again in other words, and that the search for one that is not held names no jurisdiction. The list of acts that goes with a question SHALL name the jurisdiction of each act.

#### Scenario: The rule in every variant
- **WHEN** a question is asked with each of the four variants
- **THEN** the system prompt holds the rule, and the list of acts names each act's jurisdiction

#### Scenario: Two jurisdictions compared
- **WHEN** a question asks how two jurisdictions treat the same thing, and the model gives a claim for each
- **THEN** one answer holds both claims, each with its own jurisdiction, and the notices of both acts

#### Scenario: Jurisdiction not held
- **WHEN** a question asks about a jurisdiction whose law is not held, and the model names that law as missing but adds a claim from another act
- **THEN** the model gets the error once; when it then gives only what is missing, the outcome is `NOT_FOUND` with that part, and the reply holds no claim and no act

#### Scenario: Question that points to no jurisdiction
- **WHEN** such a question is asked with a variant that searches
- **THEN** the system prompt tells the model to search each jurisdiction in the list before it leaves one out, and the prompt of `one-search` does not
