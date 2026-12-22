# Spec Delta

## ADDED Requirements

### Requirement: One search can answer
With the variant `one-search`, code SHALL search once with the question, within its limit to acts, and give the model the first provisions with their whole text, fenced as data, in one call without tools. The number of provisions SHALL be the setting `regulation.one-search.provisions`, from 1 to 20. The reply SHALL have the same form and checks as in the other variants: citations, one repair, "not found", outside act and notice.

#### Scenario: Answered in one call
- **WHEN** a question is asked with the variant `one-search`
- **THEN** one request goes to the model, it offers no tools and holds the provisions found, and the answer cites one of them

#### Scenario: Wrong citation
- **WHEN** the model cites a provision it was not given
- **THEN** it is told so once, and a second wrong answer ends the run as `INVALID_ANSWER`

#### Scenario: Not found
- **WHEN** the model says that the provisions do not answer the question and names an outside act that one of them names
- **THEN** the outcome is `NOT_FOUND`, with the missing part and that act

#### Scenario: Limited to an act
- **WHEN** the question is limited to one act
- **THEN** the model gets provisions of that act only

### Requirement: The first search takes any question
The first search SHALL use the longest beginning of the question, cut at a space, that has at most 400 characters and that the embedding model can read. The model SHALL still get the whole question.

#### Scenario: Long question
- **WHEN** a question has 2,000 characters
- **THEN** it is searched for by its beginning and answered

### Requirement: The question is checked before the first search
With the variant `one-search`, the guards SHALL check the question before the search and before any model call. The limits on tokens and time SHALL hold as in the other variants.

#### Scenario: Injected instruction
- **WHEN** a question trips a guard
- **THEN** the outcome is `GUARD_TRIPPED`, and no request goes to the model

#### Scenario: Time is up
- **WHEN** the reply comes after the time limit
- **THEN** the outcome is `TIMEOUT`, and no answer is given

## MODIFIED Requirements

### Requirement: The variant is a setting
`regulation.variant` SHALL choose the tools and the system prompt together: `graph`, the default, has all four lookups, `search` has only `search_provisions` and `read_provision`, and `one-search` has no tools. A prompt SHALL name only tools its variant has. An unknown variant SHALL stop the start.

#### Scenario: Default
- **WHEN** a question is asked without the setting
- **THEN** the request offers all four lookups and `final_answer`

#### Scenario: Search only
- **WHEN** the agent runs with the variant `search`
- **THEN** the request offers neither `follow_references` nor `look_up_term`, and its prompt names neither

#### Scenario: No tools
- **WHEN** the agent runs with the variant `one-search`
- **THEN** the request offers no tools, and its prompt names none
