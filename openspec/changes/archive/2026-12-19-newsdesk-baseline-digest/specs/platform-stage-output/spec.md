## ADDED Requirements

### Requirement: A stage call names its stage and input
Every stage call SHALL name its stage and the input it was given (item or story numbers), so a recording can be matched to it whatever the prompt's wording. On Anthropic options the request SHALL carry them in the `X-Stage` and `X-Stage-Input` headers, the repair and a call to the fallback model included. They SHALL NOT appear in the request's body, and the header names SHALL NOT name the project.

#### Scenario: First call and repair
- **WHEN** the stage `berths` is called with items 1 and 2 and needs its repair
- **THEN** both requests carry `X-Stage: berths` and `X-Stage-Input: items=1,2`, and the body is the same as without them

#### Scenario: Fallback model
- **WHEN** the call goes to the fallback model
- **THEN** that request carries the same two headers

#### Scenario: Options of another provider
- **WHEN** the stage's options are not Anthropic's
- **THEN** the call is made without the headers
