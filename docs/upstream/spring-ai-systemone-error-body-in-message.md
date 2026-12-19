# Spring AI 2.1: `SystemOneApiException` carries the server's error body in its message, so it reaches logs and spans

## Summary

When System One answers with an error, Spring AI's client puts the server's description, or the whole response body when it cannot parse one, into the exception's message. The client's own retry listener logs the failure at warn. An error body can repeat the input it refuses, so an application that keeps people's text out of logs and traces cannot use the client as it comes.

## Versions

| Component | Version |
| --- | --- |
| Spring AI (`spring-ai-systemone`) | 2.1.1 |
| Spring Boot | 4.2.1 |
| Java | 25 |
| Call path | blocking, `SystemOneDecisionModel.call` |

## What the input is

Any answer with status 4xx or 5xx whose body holds a description, for example a 422 of this shape (made up for our test):

```json
{"detail":[{"type":"too_long","loc":["state"],"msg":"<text of the request>","input":"<text of the request>"}]}
```

## What the library does with it

Read from the 2.1.1 sources: `SystemOneResponseErrorHandler.handle` reads the body and calls `toException`, whose `buildMessage` appends `SystemOneErrorDetail.parse(body)`, or the raw body when that gives nothing. The retry template from `SystemOneRetryUtils` logs each retry at warn.

| | Expected | Actual |
| --- | --- | --- |
| Exception message | status, endpoint and request ID | also the server's description or the raw body |
| Span of the failed call | no request text | the exception with that message |

## How to reproduce

Stub `POST /v1/systemone` with status 422 and the body above, the description being a marker word, and call the model with tracing on. The finished spans hold the marker word. Our test `ScreeningPrivacyBusinessTest` fails in this way when the library's error handler is used.

## Impact

Message text of people can end up in logs and traces, where it is kept longer and read by more people than the application intended.

## Suggested fix

Leave the body out of the message. It is already available through `body()`.

## Workaround in use

`ScreeningConfiguration` in `agents/repodesk` gives the client an error handler that builds the same typed exceptions with a `null` body, and a `RetryTemplate` without the logging listener. Rejected: catching the exception in the adapter, since the span is written before. Covered by `ScreeningPrivacyBusinessTest`.

## Not covered

Whether TypeSafe's real error answers repeat the input was not checked. The streaming path was not tried. Request bodies logged by `RestClient` at debug are a separate matter: the agent keeps that logger at info.
