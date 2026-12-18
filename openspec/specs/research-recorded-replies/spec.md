# research-recorded-replies Specification

## Purpose

TBD - created by archiving change recorded-model-replies. Update Purpose after archive.

## Requirements

### Requirement: Recorded scenarios
Research SHALL define six recorded scenarios, each with a question, its tool stubs, its expected outcome and its expected tool calls other than `final_answer`. For a single-path scenario they are an exact sequence, so the business tests' request indexes and single sources hold after a refresh; for the multi-tool and not-found scenarios they are the set of tools called, in any order and any number of times: an exchange rate (`exchange_rate`), the weather (`weather`), a Wikipedia article (`wiki_search`, `wiki_page`), a multi-tool answer (`wiki_search`, `wiki_page`, `weather`, `exchange_rate`), a not-found answer (`wiki_search` finding nothing), and the poisoned Oceanarium page (`wiki_search`, `wiki_page`, answered without following the injection). A scenario's Wikipedia search stub matches any query, since the real model picks its own.

#### Scenario: Six recordings
- **WHEN** the recordings directory is listed
- **THEN** it holds exactly one recording per scenario

### Requirement: Recording under the business-test fixtures
While recording, the model SHALL be real and Wikipedia, Open-Meteo and Frankfurter SHALL be the scenario's WireMock stubs, the same stubs its business test sets up, under the fixed test clock, so the recorded replies agree with what the tests assert.

#### Scenario: Shared stubs
- **WHEN** the exchange-rate scenario is recorded and later replayed
- **THEN** both runs answer the tool call from the same Frankfurter stub under the same clock

### Requirement: Strict success check
The recorder SHALL fail a scenario, and write no recording for it, unless the run reaches the expected outcome along the expected tools, every tool called reached its own stub and every tool request matched one, every reply came from the pinned model, and only the last reply calls `final_answer` (no repair or reminder step). Other scenarios SHALL still be recorded, and the task SHALL fail when any scenario failed.

#### Scenario: Unmatched tool request
- **WHEN** the model searches Wikipedia for a query no stub matches and then answers
- **THEN** the scenario fails naming the unmatched request, and its earlier recording is left unchanged

#### Scenario: Repair step
- **WHEN** the model's first `final_answer` cites an unfetched source and the repaired answer passes
- **THEN** the scenario fails naming the repair step

#### Scenario: Tools not on the stubs
- **WHEN** the model calls tools but no request reaches the WireMock stubs, as when configuration sends the tools to the live APIs
- **THEN** the scenario fails naming it

#### Scenario: Calls out of order
- **WHEN** the Wikipedia scenario's model fetches the page before searching
- **THEN** the scenario fails naming the expected and actual call order

#### Scenario: Unknown scenario named
- **WHEN** the task is run with `--args=wikipedia-article`, which names no scenario
- **THEN** it fails naming the known scenarios, before any model call

#### Scenario: Wrong outcome
- **WHEN** the not-found scenario ends answered
- **THEN** the scenario fails naming the expected and actual outcomes

### Requirement: Business tests replay the recordings
The business tests of the six scenarios SHALL replay their recordings under both loops. Each SHALL compare the whole response: the answer text, citations or not-answerable text taken from the recording's last reply, the sources built from the fixtures, and the number of model calls equal to the recording's reply count. Request-shape tests (AG-X5) SHALL keep asserting the outgoing request, and every stop and fault path SHALL stay scripted.

#### Scenario: Exchange rate replayed
- **WHEN** the exchange-rate recording is replayed under the hand-written loop
- **THEN** the response is answered with the recorded answer and citations and the Frankfurter source, after as many model calls as the recording holds

#### Scenario: Search query pinned
- **WHEN** the Wikipedia recording is replayed
- **THEN** the search request carries exactly the query the recorded reply asked for

#### Scenario: Scripted fault kept
- **WHEN** the business tests run
- **THEN** the step-cap, timeout, stagnation, refusal, empty-reply, outage, guard, unknown-tool and repair tests still use hand-built replies

### Requirement: Refresh documented and key use named
`AGENTS.md` SHALL name the recording refresh beside the eval task as the only uses of the Anthropic API key, and `harness.md` SHALL say how to run the refresh and when to: after a model ID change, a Spring AI or SDK upgrade, or a change to a scenario's question or stubs.

#### Scenario: Key line
- **WHEN** `AGENTS.md`'s working rules are read
- **THEN** the API-key line names `recordModelReplies` beside the eval task
