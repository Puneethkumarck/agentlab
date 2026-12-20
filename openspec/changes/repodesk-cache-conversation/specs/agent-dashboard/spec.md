## ADDED Requirements

### Requirement: The cache shows what it saves
The dashboard SHALL show, for the chosen agent and time, the dollars that caching saved and the share of the input tokens that came from the cache. The saving SHALL be what reads saved minus what writes cost extra, and may be negative.

#### Scenario: Cached runs
- **WHEN** runs of the chosen time read most of their input from the cache
- **THEN** the dashboard shows a positive saving in dollars and the share as a percentage
