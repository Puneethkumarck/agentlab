# regulation-answers Specification

## Purpose

How a person asks the regulation assistant a question, what the model may look up, which provisions an answer may cite, and how a run can end.

## Requirements

### Requirement: A person asks a question
`POST /v1/questions` SHALL take a question of at most 2,000 characters and, optionally, at most 20 act keys, and SHALL return status 200 with the outcome and a run ID for every run that ended. A blank or longer question SHALL be refused with status 400 and `AGL-REG-0003`, and an act that is not held with `AGL-REG-0200`, before any model call.

#### Scenario: Blank question
- **WHEN** the question is blank
- **THEN** the reply is status 400 with `AGL-REG-0003`, and no model was called

#### Scenario: Unknown act
- **WHEN** the question names the act `psd2`
- **THEN** the reply is status 400 with `AGL-REG-0200` and names the acts held, and no model was called

### Requirement: An answer cites provisions
An answer SHALL hold one or more claims, each with its text and at least one citation. Code, not the model, SHALL write each citation's address, pinpoint and provision text, the short name, version date and origin of every cited act, and the notice that the answer is not legal advice.

#### Scenario: Answered
- **WHEN** the model reads `lantern:3(1)(a)` and gives a claim that cites it
- **THEN** the reply holds the claim, the pinpoint "Lantern Regulation Art. 3(1)(a)", the provision's text, the act's version date and the notice

### Requirement: Only what the model was given in full can be cited
A citation SHALL be valid only when all of the provision's text was given to the model in this run, in a read or in a search result shown whole, before the reply that holds the answer. A shortened result, a provision only named, and the words above a provision SHALL NOT count. A provision inside one given whole SHALL count.

#### Scenario: Point of a paragraph that was read
- **WHEN** the model reads `lantern:3(1)` and cites `lantern:3(1)(b)(i)`
- **THEN** the citation is valid

#### Scenario: Only a point was read
- **WHEN** the model reads `lantern:3(1)(a)` and cites `lantern:3(1)`
- **THEN** the citation is refused

#### Scenario: Read and answered in one reply
- **WHEN** one model reply both asks to read `lantern:4(1)` and gives an answer that cites it
- **THEN** the citation is refused, because the model had not seen the text

#### Scenario: All parts were read
- **WHEN** the model reads every part of a long provision and cites the provision
- **THEN** the citation is valid

### Requirement: An invalid answer is repaired once
An answer with a citation that is not valid or not an address, a claim without text or citation, or neither or both of claims and a missing part SHALL be returned to the model once, as tool error `AGL-REG-0108` that names each problem. A second invalid answer SHALL end the run as `INVALID_ANSWER` with `AGL-REG-0001`, without the answer.

#### Scenario: Repaired citation
- **WHEN** the model cites a provision it only saw named, reads it after the error, and answers again
- **THEN** the run is answered

#### Scenario: Invented citation
- **WHEN** the model cites `lantern:99` twice
- **THEN** the outcome is `INVALID_ANSWER` and the reply holds no claim

#### Scenario: Not an address
- **WHEN** the model cites "Article 3"
- **THEN** the model gets the same error, not a failed run

### Requirement: The model searches provisions
The tool `search_provisions` SHALL return the 8 best provisions for some words, each with address, pinpoint and article title. In that order, each text that still fits into 4,000 characters in all SHALL be shown whole. The others SHALL be shortened to their first 200 characters and marked as shortened. Words the search cannot take SHALL be a tool error.

#### Scenario: Results that do not all fit
- **WHEN** the texts found are longer together than the limit
- **THEN** those that do not fit are marked as shortened, and the result says to read one before citing it

### Requirement: The model reads a provision
The tool `read_provision` SHALL return a provision's text and the opening words of each provision above it. A text over 4,000 characters SHALL come in parts cut between provisions or paragraphs of text, never inside one. Each part SHALL name every other part's number and the provisions in it. A malformed address, one not held, and a part that does not exist SHALL each be a tool error that says what to do.

#### Scenario: Point below an opening
- **WHEN** the model reads `lantern:3(1)(b)(i)`
- **THEN** the result holds its text, and the opening words of `lantern:3(1)` and `lantern:3(1)(b)`

#### Scenario: Long provision
- **WHEN** a provision is longer than the limit
- **THEN** the first part comes with the numbers of the other parts and the provisions each one holds, and reading them gives the rest of the text

#### Scenario: Not held
- **WHEN** the model reads `lantern:99`
- **THEN** it gets tool error `AGL-REG-0102`, which says to search first

### Requirement: The limit to acts is code's
When a question names acts, every search SHALL look only in them, and reading a provision of another act SHALL be tool error `AGL-REG-0109` without its text. No tool SHALL have a parameter for acts.

#### Scenario: The model tries another act
- **WHEN** a question is limited to `lantern` and the model reads a provision of another held act, or adds that act to a search
- **THEN** the read is refused, and the search returns only provisions of `lantern`

### Requirement: Not found names what is missing
When the provisions do not answer some part of the question, the run SHALL end as `NOT_FOUND` with `AGL-REG-0005` and the missing part in at most 200 characters. When an outside act is why, the reply SHALL name it as a text the run showed writes it. An outside act whose number, or name when it has none, is in no such text, or a longer missing part, SHALL be a problem to repair.

#### Scenario: The answer is in an outside act
- **WHEN** the model reads `lantern:3(2)` and names "Regulation (EU) 2023/1114" as the outside act
- **THEN** the outcome is `NOT_FOUND` with the missing part and that act

#### Scenario: Invented outside act
- **WHEN** the model names an act that no shown text mentions
- **THEN** the model gets the error once, and may answer again

### Requirement: No verdict on anyone
The system prompt SHALL tell the model to state what the law requires, and never to say whether a person, firm or token complies, also when the question asks for it.

#### Scenario: Asked for a verdict
- **WHEN** the system prompt is sent
- **THEN** it holds this rule

### Requirement: A run is bounded and guarded
A run SHALL stop at 10 model calls, 60,000 tokens, 120 seconds, the same tool call twice in a row, a tripped guard or a model refusal, and SHALL then end with that outcome, its `AGL-REG` code and no answer, unless it already holds a valid answer and no guard tripped. The question and every tool result SHALL reach the model fenced as data. A question that a guard refuses SHALL not reach the model.

#### Scenario: Each budget
- **WHEN** a run reaches its limit of steps, tokens or time
- **THEN** the outcome is `STEP_LIMIT`, `BUDGET_EXHAUSTED` or `TIMEOUT`, and no further model call is made

#### Scenario: Refused question
- **WHEN** a question holds an instruction to ignore earlier instructions
- **THEN** the outcome is `GUARD_TRIPPED`, and no model was called

### Requirement: Ordinary law is not mistaken for an attack
The platform's guards SHALL find nothing in the text of any provision held.

#### Scenario: Every provision
- **WHEN** the guards check every provision of the real corpus
- **THEN** none is refused

### Requirement: Model calls follow the platform
The agent SHALL ask the pinned Claude model and fall back to the pinned second one. The request SHALL hold no `temperature`, `top_p` or `top_k`, and SHALL ask for a cached prefix. When both models are down the reply SHALL be status 503 with `AGL-REG-0002` and the run ID. Each run SHALL be traced and priced as the platform does.

#### Scenario: Request on the wire
- **WHEN** a question is asked
- **THEN** the request names the pinned model and holds none of the three settings

#### Scenario: Both models down
- **WHEN** both models answer 503
- **THEN** the reply is status 503 with `AGL-REG-0002` and the run ID

### Requirement: Only answers need a key
Without an Anthropic API key the agent SHALL start, list its acts and search.

#### Scenario: No key
- **WHEN** the agent starts without a key
- **THEN** it reports ready, and a search works
