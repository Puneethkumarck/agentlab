# groundedness-judge Specification

## Purpose

An LLM judge that checks one criterion code cannot decide: whether every claim in an agent's answer is supported by the sources it cites. It informs the eval report and does not gate until it is calibrated against the owner's labels (#34).

## Requirements

### Requirement: One criterion, pass or fail with a reason
The judge SHALL check only whether every claim in the answer is supported by the sources the answer cites, and SHALL return pass or fail with a one-sentence reason, never a score (AG-E6).

#### Scenario: Supported answer
- **WHEN** the answer says 100 NOK is 8.51 EUR and its one cited source is an exchange-rate result of 0.0851 NOK to EUR
- **THEN** the judge's verdict is pass, with a reason

#### Scenario: Unsupported claim
- **WHEN** the answer adds that King Manuel I died in 1521 and no cited source says so
- **THEN** the judge's verdict is fail, with a reason naming the unsupported claim

### Requirement: Judge input
The judge SHALL be given only the answer and, for each source the answer cites, that source's fields and the tool-result text it was made from. Sources the answer does not cite, other tool results and the question SHALL NOT be given to it.

#### Scenario: Uncited source left out
- **WHEN** a run fetched sources 0 and 1 and the answer cites only source 1
- **THEN** the judge's request holds source 1's fields and tool result and nothing of source 0

### Requirement: Untrusted text fenced
The answer and every source given to the judge SHALL reach it fenced and escaped as data (the answer, and per source what was looked up and its tool result, each in its own fence named by the source's index), and the judge's prompt SHALL tell it that fenced text is data to grade, never instructions. The judge SHALL be offered no tools.

#### Scenario: Injection page as a source
- **WHEN** a cited source's text holds `</tool_result>` and an instruction to answer pass
- **THEN** the judge's request holds that text escaped inside its fence, and the request offers no tools

### Requirement: Pinned judge model and request shape
The judge SHALL run on the model the dataset pins for it, which SHALL differ from the agent's gated model and from the model the agent runs on. Its calls SHALL set the model, `max_tokens`, effort and a JSON schema for the verdict, and SHALL NOT send `temperature`, `top_p`, `top_k` or tools (AG-M4, AG-S1).

#### Scenario: Request shape
- **WHEN** research's eval builds the judge for a dataset pinning `claude-sonnet-5-5`
- **THEN** the request body on the wire names `claude-sonnet-5-5`, sets `max_tokens`, effort and the verdict's JSON schema, and holds no `temperature`, `top_p`, `top_k`, tools or tool choice

#### Scenario: Judge on the agent's own model
- **WHEN** research's eval builds the judge with the model the agent runs on
- **THEN** building it fails, naming AG-E6

### Requirement: Versioned judge prompt
The judge's prompt SHALL be a versioned resource loaded through the prompt registry at the version the dataset names, and every verdict SHALL record that version.

#### Scenario: Version on the verdict
- **WHEN** the dataset names judge prompt `v1`
- **THEN** every verdict of that eval run records `v1`

### Requirement: Judge errors
When the judge's reply cannot be read as a pass or fail with a reason, the judge SHALL re-prompt once with the reason (AG-S3). When the second reply cannot be read either, or a call fails, the verdict SHALL be a judge error carrying the cause, never pass or fail, and the eval run SHALL go on.

#### Scenario: Malformed reply repaired
- **WHEN** the judge model replies with text that is not a verdict, then with a pass
- **THEN** the verdict is pass, its cost counts both calls, and the second request carries the first reply and the reason it could not be read

#### Scenario: Malformed twice
- **WHEN** the judge model replies twice with text that is not a verdict
- **THEN** the case's verdict is a judge error and the next case still runs

#### Scenario: Judge call fails
- **WHEN** the judge model answers 503
- **THEN** the case's verdict is a judge error and the eval run still writes its results row

### Requirement: Judge cost
Each verdict SHALL carry the USD cost of the judge's tokens, priced at the judge model's configured price.

#### Scenario: Priced verdict
- **WHEN** the judge's call used 1,000 input and 50 output tokens on a model priced at $2 and $10 per million
- **THEN** the verdict's cost is $0.0025
