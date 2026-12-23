# Slack Java SDK 1.61: Socket Mode stops reconnecting after one `ok: false` from apps.connections.open

## Summary

When `apps.connections.open` answers `ok: false` while the session monitor reconnects, the monitor ends and never runs again. The process stays up, receives no more events and logs nothing further. A failed WebSocket handshake after a successful call is also not reported to the caller of `connectToNewEndpoint()`.

## Versions

| Component | Version |
| --- | --- |
| `com.slack.api:slack-api-client` | 1.61.0 |
| `org.java-websocket:Java-WebSocket` | 1.6.0 |
| Spring Boot | 4.2.1 |
| Java | 25 |
| Call path | `SocketModeClientJavaWSImpl` with the session monitor on (the default) |

## What the input is

An error answer in Slack's documented form, such as `{"ok":false,"error":"internal_error"}` or `ratelimited` ([apps.connections.open](https://docs.slack.dev/reference/methods/apps.connections.open)).

## What the library does with it

Read from the 1.61.0 source.

- `Slack.issueSocketModeUrl(String)` throws `IllegalStateException` when the answer is not ok.
- `SocketModeClientJavaWSImpl.maintainCurrentSession()` catches only `IOException` around `connectToNewEndpoint()`.
- `SocketModeClient.initializeSessionMonitorExecutor(long)` runs it in `scheduleWithFixedDelay` without a catch. By the JDK's contract, an exception suppresses every later run.
- `connectToNewEndpoint()` ends in `WebSocketClient.connect()`, which starts a thread and returns, so a refused handshake shows only in `onError`.

| | Expected | Actual |
| --- | --- | --- |
| One `ok: false` while reconnecting | logged, tried again at the next interval | the monitor ends without a log line |
| Handshake refused after a good URL | the caller can tell | `connectToNewEndpoint()` returns normally |

## How to reproduce

Point `SlackConfig.setMethodsEndpointUrlPrefix` at a stub and connect. Let the stub answer the next `apps.connections.open` with `ok: false`, and the ones after it normally. Close the socket from the server. No further `apps.connections.open` arrives.

## Impact

A bot on Socket Mode goes silent until someone restarts it, after one short failure on Slack's side.

## Suggested fix

Catch `Exception` in the monitor's scheduled task and log it, or let `issueSocketModeUrl` throw an `IOException` for `ok: false`. Offer a connect that completes when `hello` arrives.

## Workaround in use

`platform-slack`, which the team Slack agent uses, switches the monitor off. `SlackConnection` overrides `connectToNewEndpoint()`, so a `disconnect` message reaches `SlackSocket`, whose one thread does all the connecting: it opens a connection, waits for the first message (`hello`), closes the old one, and after any failure tries again. Catching the exception around the SDK's own monitor was not possible, because the task is created inside the SDK. `ReconnectBusinessTest` and `SlackFailureLoggingBusinessTest` cover it.

## Not covered

The silent end of the monitor was read in the source, not run. The Tyrus backend was not checked.
