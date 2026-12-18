# Design

## Context

Research's business tests script every Anthropic reply by hand through `AnthropicStubs` on the shared WireMock server. `stubConversation(bodies...)` already serves bodies in sequence through a WireMock scenario without matching the request body. The paid eval (`:agents:research:eval`) is a `JavaExec` over the `eval` source set, which sees `main` and `testFixtures`, boots `ResearchApplication` with `SpringApplicationBuilder`, and its compile is hooked into `fast` (learnings, #14). The root build strips `ANTHROPIC_API_KEY` from every `Test` task (#42).

## Goals / Non-Goals

**Goals:** real reply bytes in the happy-path business tests; one key-gated task to refresh them; a recorder strict enough that a recording never holds an error or a repair step; reusable by later agents.

**Non-Goals:** recording stop and fault paths; matching requests during replay; re-recording on every run; changing ADR-0001 or AG-X6 (#79).

## Decisions

### Capture with a WireMock proxy, store bodies only

The recorder starts a WireMock server whose `/v1/messages` stub proxies to `https://api.anthropic.com` and points `spring.ai.anthropic.base-url` at it, as `EvalWikipedia` proxies Wikipedia. After the run it reads the serve events for `/v1/messages`, keeps the `200` ones, sorts them by logged time (the journal is newest-first), un-gzips a compressed body, and parses each as JSON; a body that does not parse fails that scenario only. It matches `/v1/messages` by path, so a query string does not hide a reply. Headers are never read into the recording, so the key, organization ID and `request-id` cannot leak; the top-level message `id` is replaced by `msg_recorded_<n>`. The proxy takes its target URL, so its test runs against a stand-in WireMock "API".

Alternative considered: recording at the Spring AI `ChatModel` level (`RecordingChatModel`). Rejected by the issue: it records Spring AI's parse, not the bytes.

### Recording file

`ModelRecording(String scenario, String question, String model, LocalDate recordedAt, List<JsonNode> replies)`, written pretty-printed to `src/businessTest/resources/recordings/<scenario>.json` and loaded from the classpath in tests. The model is taken from the replies; replies naming two models fail the scenario (a fallback happened). The date is the UTC date of the run.

### Scenarios are shared fixtures

`RecordedScenario` (research `testFixtures`) holds each scenario's ID, question, expected outcome, expected tool path and a method that sets up its stubs on given `FrankfurterStubs`, `WikipediaStubs` and `OpenMeteoStubs`. The recorder and the business test call the same method, so the recorded tool calls hit the stubs the replay hits. The expected calls are an exact sequence for the single-path scenarios, which the business tests index into, and a set for the multi-tool scenario (three tools in one step, sources derived from the recording) and the not-found one (the model may search several times).

The Wikipedia search stub of a recorded scenario matches any `srsearch` value: the real model picks its own query, and replay sends back whatever it picked. Page titles, places and currency pairs stay exact; a miss there fails the strict check and is fixed by rewording the question.

### Strict success check

After each scenario's run the recorder checks, from the captured bodies and WireMock's journal: outcome; the tools called (from the `tool_use` blocks of all replies but the last); each called tool's stub path among the requests the stubs served; `findAllUnmatchedRequests()` empty; one model across replies; the last reply's only tool call is `final_answer`, and no earlier reply calls it. Any miss fails the scenario with the reason and writes nothing; the next scenario still runs (stubs, journal and the app's caches reset in between); the shared WireMock server is stopped at the end, or its threads keep the task alive; a thrown error fails only its scenario; unknown scenario IDs fail the task before the app starts; the task exits non-zero at the end when any failed.

### The recorder program

`com.agentlab.research.evals.RecordModelReplies` lives in the `eval` source set, so it needs no new source set and the fast gate already compiles it. It boots `ResearchApplication` plus `FixedClockConfiguration`, passing its settings as command-line arguments because `SpringApplicationBuilder.properties` sets defaults that `application.yml`'s live API URLs override (the first recording run hit the live APIs this way), with the tool URLs on the shared WireMock server, the Anthropic base URL on the proxy, `max-retries` 0 and the framework loop, and asks each question through `ResearchEngine` as `ResearchEvalTarget` does.

### The Gradle script

`platform-test/model-recordings.gradle` adds `modelRecordings(mainClass, classpath)` to the applying project, which registers `recordModelReplies` (`JavaExec`, group `verification`, `workingDir` the project) with the same `onlyIf` key check as `eval`. Research applies it with the `eval` source set's runtime classpath. Nothing depends on the task.

### Tests replay and derive

`AnthropicStubs.replay(ModelRecording)` serves the bodies as text. `RecordedAnswer.of(recording)` (research `testFixtures`) reads the last reply's `final_answer` input: answer, citations or not-answerable text. Each converted test compares the whole `ResearchResponse` built from that and the fixtures' sources, and asserts the call count equals the reply count. The multi-tool test orders the expected sources by the recording's tool-call order. `shouldReturnConversionComputedByCodeToModel` reads the tool result at request 1, which the exact call sequence guarantees; the Wikipedia and poisoned-page tests assert the search request carried exactly the recorded query, since the any-query stub no longer pins it. `shouldHandPageToModelEscapedInsideOneFence` and `shouldTripGuardWhenModelEchoesInjection` stay scripted: they test our fencing and guard, not a real reply.

### Secret scan

`RecordingsTest` (research unit test) reads every committed recording and fails on `sk-ant-`, `x-api-key`, `anthropic-organization-id`, `request-id` or `req_[A-Za-z0-9]`, and checks each file parses as a `ModelRecording` whose scenario matches its file name. It declares the recordings directory as a task input (learnings, #42 and #15).

## Risks / Trade-offs

- [The model's wording changes per refresh] → tests derive text from the recording, so a refresh needs no test edit.
- [A refresh records a different tool path] → the strict check fails the scenario; reword the question.
- [Thinking blocks with signatures are replayed to our own code only] → the signature is sent back to WireMock, never to the API.
- [Paid] → six scenarios, a few cents; run by the owner or with the owner's approval only (AGENTS.md).

## Migration Plan

Record once in this change, with the owner's approval (#78, 2026-12-18). Later refreshes follow `harness.md`.

## Open Questions

None.
