## MODIFIED Requirements

### Requirement: An answer cites provisions
An answer SHALL hold one or more claims, each with its text and at least one citation. Code, not the model, SHALL write each citation's address, pinpoint and provision text, the short name, version date, origin, jurisdiction, notice and missing amendments of every cited act and of no other, the jurisdictions each claim is about, and the notice that the answer is not legal advice.

#### Scenario: Answered
- **WHEN** the model reads `lantern:3(1)(a)` and gives a claim that cites it
- **THEN** the reply holds the claim, the pinpoint "Lantern Regulation Art. 3(1)(a)", the provision's text, the act's version date, jurisdiction and notice, and the notice that this is not legal advice

#### Scenario: Claim that rests on two jurisdictions
- **WHEN** one claim cites acts of two jurisdictions and another claim cites one of them
- **THEN** the first claim names both, each once, and the second only its own

#### Scenario: Two acts held, one cited
- **WHEN** the answer cites one of two acts held
- **THEN** the reply holds the notice of that act only

#### Scenario: Answer saved before
- **WHEN** the ID of a run that was answered before acts had a jurisdiction is sent again
- **THEN** the saved answer names the jurisdiction and the notice of each act it cites
