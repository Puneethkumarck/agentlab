# prompt-caching Specification

## Purpose

Keeps what every call of a run sends again (the system prompt, the tool definitions and the conversation so far) in Anthropic's prompt cache, so later calls do not pay full price for it.

## Requirements

### Requirement: System prompt and tools marked for caching
Every request agent 1 sends to an Anthropic model SHALL carry an ephemeral prompt-cache mark on the system prompt, the last tool definition, the last user message and, once a tool has returned, the last tool result, and no others, under both loops and on the fallback model. Requests to other providers SHALL carry no cache marker.

#### Scenario: First and second call of a run under either loop
- **WHEN** a run makes two model calls, the second answered with a reply reporting cache-read tokens
- **THEN** both requests carry a mark on the system prompt, the last tool definition and the question, and the second also on the tool result

#### Scenario: Several tool calls
- **WHEN** a run calls tools in two steps and then answers
- **THEN** the third request marks only the newest tool result, and no request has more than four marks

#### Scenario: Fallback model
- **WHEN** the primary model fails and the run switches to the fallback model
- **THEN** the fallback request carries the same cache markers

#### Scenario: Cost and budget of cached tokens
- **WHEN** a reply reports tokens read from and written to the cache
- **THEN** the run's cost counts each at its own price, and the token budget counts all of them

#### Scenario: Owner eval run
- **WHEN** the owner runs `./gradlew :agents:research:eval` with an API key (never an agent run or a gate)
- **THEN** the transcripts show cache-read tokens on the second and later calls of a run, and `results.md` and the README record the new cost per task

#### Scenario: Other provider
- **WHEN** the configured provider is not Anthropic
- **THEN** the model options carry no cache setting

### Requirement: The cached prefix is identical between calls
Within one run, the system prompt and tool definitions SHALL be sent byte-for-byte the same on every call, and each request's messages SHALL begin with the previous request's messages, unchanged apart from the cache marks, so nothing earlier in the history is edited (AG-M10).

#### Scenario: Tool call then answer
- **WHEN** a run calls a tool and then answers
- **THEN** the second request's system prompt and tools equal the first's, and its messages start with the first request's messages

#### Scenario: Final-answer repair
- **WHEN** the model ends a reply without calling `final_answer` and the run sends a reminder
- **THEN** the reminder request's messages start with the previous request's messages, unchanged apart from the cache marks, and the reminder carries the mark of the last user message

### Requirement: Caching stays in the model adapter
No class in the domain or application layer SHALL name prompt caching; the setting SHALL live in the infrastructure model adapter's provider options (AG-M2).

#### Scenario: Architecture rules
- **WHEN** the architecture tests run
- **THEN** they pass, and no domain or application class depends on a provider cache type
