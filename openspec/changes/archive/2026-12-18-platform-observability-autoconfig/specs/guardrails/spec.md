# Spec Delta

## MODIFIED Requirements

### Requirement: Content capture off
The chat and tool observations SHALL NOT capture prompts, completions or tool arguments and results.

#### Scenario: Configuration pinned
- **WHEN** the research service's resolved configuration is read
- **THEN** prompt logging, completion logging and tool content capture are all off

#### Scenario: Platform default
- **WHEN** an application that depends on the platform and sets none of these switches starts
- **THEN** prompt logging, completion logging and tool content capture are all off
