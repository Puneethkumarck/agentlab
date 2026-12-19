# Design

## D1. Stage data is a list beside the replies

`ModelRecording` gets `requests`, a list of `StageRequest(stage, input)` that is either empty or as long as `replies`, reply by reply. The reply bodies stay exactly what the API sent, and the code that reads them does not change. An empty list is left out of the file, so agent 1's files stay as they are.

Rejected: wrapping each reply as `{stage, input, body}` (changes every file and reader), and adding fields to the body (it would no longer be the API's bytes).

Only these two headers' values are written. They hold a stage name and item or story numbers, nothing about the account.

## D2. The file decides how it is replayed

`replay` matches by stage when the recording has stage data and goes in order when it has none. There is no switch to set wrongly. A recording where only some replies name a stage is refused.

## D3. Occurrences are claimed atomically by a WireMock extension

WireMock's scenarios match a stub and move the state in two steps, so two identical requests at once could get the same reply. One response transformer, registered on `SharedWireMock`, looks up the replies for the request's stage and input and claims the next with an atomic counter. The counters belong to one stub, and each `replay` makes a new stub, so nothing carries over between tests. On a server without the extension the stub answers with an error that says so.

## D4. An unrecorded request is a 400, and the test base reports it

The reply is a 400 whose message names the stage, the input and the occurrence. A 400 is neither retried nor sent to the fallback model, so the cause is not buried. The API under test hides provider errors, so `AnthropicStubs.failOnUnrecordedRequests()`, called after each business test, throws an `AssertionError` with those messages.

## D5. Header names are repeated in `platform-test`

`platform-core` tests depend on `platform-test`, so it cannot use `StageHeaders`. An integration test in `platform-core` replays through the real `StageCaller`, which fails if the names drift apart.

## Known limit

A repair carries its stage's name and input, like the call it repairs. Among identical votes, occurrence cannot tell a repair from another vote. Recorders refuse a run that needed a repair, so no recording holds one today; the parallel variant's ticket decides if that has to change.
