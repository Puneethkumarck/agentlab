# wikipedia-client Specification

## Purpose

How the research agent identifies itself to the Wikipedia API and retries its requests, so that Wikimedia's rate limits slow the agent down instead of failing its runs.

## Requirements

### Requirement: Identifying User-Agent
Every request to Wikipedia SHALL carry, by default, a `User-Agent` in Wikimedia's policy form `<client>/<version> (<contact>)`. The client name SHALL name the project and contain "bot", and the contact SHALL be the repository URL, with no email address. A configured value SHALL replace the default.

#### Scenario: Default User-Agent
- **WHEN** the agent sends a search or page request to Wikipedia with no `User-Agent` configured
- **THEN** the request's `User-Agent` is `AgentLabResearchBot/0.1 (https://github.com/Puneethkumarck/agentlab)`

### Requirement: Bounded retries on transient failures
A Wikipedia request SHALL be attempted at most 3 times in total. Only a 429, a 5xx, a timeout or a connection failure SHALL be retried, whatever mix of them occurs. Any other 4xx SHALL NOT be retried. A request that still fails after its attempts SHALL fail as the source being unavailable.

#### Scenario: Server error on every attempt
- **WHEN** Wikipedia answers 503 to every attempt of a page request
- **THEN** it receives exactly 3 requests and the call fails as the source being unavailable

#### Scenario: Mixed transient failures
- **WHEN** Wikipedia answers 429, then 503, then 429 to a page request
- **THEN** it receives exactly 3 requests and the call fails as the source being unavailable

#### Scenario: Rate limit, then success
- **WHEN** Wikipedia answers 429 once and then the page
- **THEN** the call returns the page after 2 requests

#### Scenario: Client error
- **WHEN** Wikipedia answers 400
- **THEN** it receives exactly 1 request

### Requirement: Rate-limit backoff honours Retry-After
After a 429 that carries a `Retry-After` header, given as delta-seconds or an HTTP-date, the next attempt SHALL wait at least that long. When the requested wait exceeds the configured maximum, including a value too large to represent, the call SHALL fail at once as the source being unavailable, without another attempt.

#### Scenario: Retry-After in seconds
- **WHEN** Wikipedia answers 429 with `Retry-After: 1` and then the page
- **THEN** the second request comes at least 1 second after the first, and the call returns the page

#### Scenario: Retry-After as an HTTP-date
- **WHEN** Wikipedia answers 429 with a `Retry-After` date 1 second after the current time, and then the page
- **THEN** the second request comes at least 1 second after the first

#### Scenario: Retry-After above the maximum
- **WHEN** Wikipedia answers 429 with a `Retry-After` longer than the configured maximum wait
- **THEN** it receives exactly 1 request and the call fails as the source being unavailable

#### Scenario: Retry-After too large to represent
- **WHEN** Wikipedia answers 429 with `Retry-After: 99999999999999999999`
- **THEN** it receives exactly 1 request and the call fails as the source being unavailable

### Requirement: Rate-limit backoff without Retry-After
After a 429 without a usable `Retry-After`, the next attempt SHALL wait the configured rate-limit delay, doubling per retry up to the configured maximum wait. A configured delay no longer than the longest 5xx backoff SHALL be rejected at startup, so a 429 always backs off longer than a 5xx.

#### Scenario: No Retry-After
- **WHEN** Wikipedia answers 429 without `Retry-After` and then the page
- **THEN** the second request comes at least the configured rate-limit delay after the first

#### Scenario: Delay doubles per retry
- **WHEN** Wikipedia answers 429 without `Retry-After` twice and then the page
- **THEN** the third request comes at least twice the rate-limit delay after the second

#### Scenario: Doubled delay capped
- **WHEN** the rate-limit delay is 3 seconds, the maximum wait 5 seconds, and a second retry follows a 429 without `Retry-After`
- **THEN** it waits 5 seconds, not 6

#### Scenario: Delay too short
- **WHEN** the configured rate-limit delay is 500 ms or less
- **THEN** the agent refuses to start

#### Scenario: Unusable Retry-After
- **WHEN** Wikipedia answers 429 with `Retry-After: soon`
- **THEN** the next attempt waits the configured rate-limit delay, as with no header
