# Spec Delta

## ADDED Requirements

### Requirement: The model follows references
The tool `follow_references` SHALL take a provision's address and a direction, and go one step. Out of a provision it SHALL give what the provision and those inside it refer to, in the law's order. Into it, it SHALL give the provisions that refer to it, then to one inside it, then to one it stands in, then to its chapter or title. Each provision SHALL come once, with address, pinpoint, article title, text, and up to 3 of the references that name it, in the law's words.

#### Scenario: Out of a provision
- **WHEN** the model follows the references out of `lantern:4`
- **THEN** it gets `lantern:3(1)(a)` and `lantern:3(1)(b)`, each with its text and the paragraph that names it

#### Scenario: Into a provision
- **WHEN** the model follows the references into `lantern:3(1)(b)`
- **THEN** it gets `lantern:4(2)`

#### Scenario: Named by its article only
- **WHEN** another provision names only Article 35, and the model follows the references into `35(1)`
- **THEN** that provision is among the results

### Requirement: References without a text are named
Out of a provision, the tool SHALL also give each title or chapter it refers to, with heading and article addresses, each outside act with its name and the place in it, each annex, and the words of each reference that code could not read. None of these SHALL count as given to the model.

#### Scenario: Outside act
- **WHEN** the model follows the references out of `lantern:3(2)`
- **THEN** it gets "Article 50" of "Regulation (EU) 2023/1114", and may name that act in a "not found"

#### Scenario: Nothing refers to it
- **WHEN** a provision holds no reference
- **THEN** the result is empty and says so, and is no error

### Requirement: A long list is bounded
Of the provisions found, the first 8 SHALL come with text, shown whole while they fit into 4,000 characters in all, and otherwise shortened and marked. Up to 40 more SHALL come as addresses only. The result SHALL say how many were left out after that and that a smaller provision narrows the list.

#### Scenario: More than fits
- **WHEN** 60 provisions refer to one
- **THEN** 8 come with text, 40 as addresses, and the result says that 12 were left out and how to narrow the list

#### Scenario: Shortened result cited
- **WHEN** the model cites a provision that a followed reference showed shortened or as an address only
- **THEN** the citation is refused

### Requirement: The model looks up a defined term
The tool `look_up_term` SHALL return each definition of a term in the acts the question may use, or in one of them, with address, pinpoint and text. Case, quotation marks and a plural "s" SHALL not matter. A term that no act defines SHALL give an empty result with at most 10 defined terms that share a word with it, other than words such as "of", and the advice to search.

#### Scenario: Defined term
- **WHEN** the model looks up "Paper lanterns"
- **THEN** it gets `lantern:2(1)` with its text, and may cite it

#### Scenario: Defined in two acts
- **WHEN** two acts define a term and the model names no act
- **THEN** it gets both definitions

#### Scenario: Not defined
- **WHEN** the model looks up "lantern"
- **THEN** it gets no definition, and "paper lantern" as a term that is defined

### Requirement: The variant is a setting
`regulation.variant` SHALL choose the tools and the system prompt together: `graph`, the default, has all four lookups, and `search` has only `search_provisions` and `read_provision`. A prompt SHALL name only tools its variant has. An unknown variant SHALL stop the start.

#### Scenario: Default
- **WHEN** a question is asked without the setting
- **THEN** the request offers all four lookups and `final_answer`

#### Scenario: Search only
- **WHEN** the agent runs with the variant `search`
- **THEN** the request offers neither `follow_references` nor `look_up_term`, and its prompt names neither

## MODIFIED Requirements

### Requirement: The limit to acts is code's
When a question names acts, every lookup SHALL use only them. Reading, following from, or looking up a term in another act SHALL be tool error `AGL-REG-0109` without its text. A reference into another held act SHALL be shown as its address only, and a provision of another act that refers here SHALL be neither shown nor counted. Only `look_up_term` SHALL take an act, and it can only narrow the limit.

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
