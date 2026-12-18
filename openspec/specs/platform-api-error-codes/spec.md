# platform-api-error-codes Specification

## Purpose

TBD - created by archiving change platform-api-error-codes. Update Purpose after archive.

## Requirements

### Requirement: Shared API error codes
`platform-core` SHALL give, for an agent prefix of capital letters, the API error codes every agent shares, as `AGL-<PREFIX>-NNNN`: 1 invalid answer, 2 model unavailable, 3 invalid request, 4 internal error, 5 not found, 6 step limit, 7 budget exhausted, 8 timeout, 9 stagnated, 10 guard tripped and 11 model refused.

#### Scenario: Codes from a prefix
- **WHEN** an agent builds its API codes from the prefix `RES`
- **THEN** model unavailable is `AGL-RES-0002` and timeout is `AGL-RES-0008`

#### Scenario: Prefix not capital letters
- **WHEN** an agent builds API codes from `res` or an empty prefix
- **THEN** it fails naming the prefix

### Requirement: Every run outcome has its code
The catalog SHALL give the code of every `RunOutcome` except `ANSWERED`, which has none, and a unit test SHALL cover every `RunOutcome` value.

#### Scenario: Outcome codes
- **WHEN** the catalog is asked for each `RunOutcome`
- **THEN** `ANSWERED` has no code, `INVALID_ANSWER` has code 1, and the other outcomes have codes 5 to 11, each a different code

### Requirement: Agent codes after the shared range
An agent's own API codes SHALL be numbers 200 to 9999: 1 to 99 SHALL stay reserved for shared conditions, and 101 to 199 are the tool error codes of the same `AGL-<PREFIX>` space.

#### Scenario: Reserved number
- **WHEN** an agent asks for its own code 99, 150 or 10000
- **THEN** it fails naming the number

#### Scenario: Own code
- **WHEN** an agent with prefix `RES` asks for its own code 200
- **THEN** it gets `AGL-RES-0200`
