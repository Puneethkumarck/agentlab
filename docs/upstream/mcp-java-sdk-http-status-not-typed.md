# MCP Java SDK 2.2: a rejected HTTP request reaches the caller without its status

## Summary

When a streamable HTTP server rejects a request, the caller of `McpSyncClient` cannot tell from a type or a field which status it was. A 401 or 403 has an exception of its own, but any other status is only text in a message, and during the lazy initialisation every failure is wrapped in a plain `RuntimeException`. A caller that retries outages and not rejections has to search the cause chain and compare text.

## Versions

| Component | Version |
| --- | --- |
| `io.modelcontextprotocol.sdk:mcp-core` | 2.2.1 |
| Spring AI | 2.1.1 |
| Spring Boot | 4.2.1 |
| Java | 25 |
| Call path | `McpSyncClient.callTool`, not initialised before, over `HttpClientStreamableHttpTransport` |

## What the input is

GitHub's MCP server 2.4.1 in HTTP mode takes a token per request. Without an `Authorization` header it answers `401 Unauthorized`. With an empty or malformed bearer token it answers `400` and the body `bad request: Authorization header is badly formatted`.

## What the library does with it

Read from the 2.2.1 source, and seen in a test for the 400.

- `HttpClientStreamableHttpTransport.sendMessage` raises `McpHttpClientTransportAuthorizationException` for 401 and 403. It extends `McpTransportException`, not `McpError`.
- `statusError` turns any other status into a `McpTransportException` whose message starts `Bad Request. Status code:400` or `Received unexpected status code: …`. The status is not a field.
- `LifecycleInitializer.withInitialization` wraps every failure of the first call in `new RuntimeException("Client failed to initialize …", ex)`.

| | Expected | Actual |
| --- | --- | --- |
| 400 on a request | an exception that carries the status | the status is only in the message |
| Rejection during initialisation | the transport's exception, or a typed one | a plain `RuntimeException` around it |

## How to reproduce

Let a stub answer every POST with 400. Build a sync client on `HttpClientStreamableHttpTransport` and call `callTool` without `initialize()`.

## Impact

A wrong setting looks like an outage, so a caller retries a request that can never succeed and reports the wrong cause.

## Suggested fix

Add the HTTP status to `McpTransportException`, and let the initialiser throw a typed exception or pass a transport exception through.

## Workaround in use

The team Slack agent's `GitHubMcpAdapter` walks the cause chain. The authorization exception, or a `McpTransportException` that holds `Bad Request. Status code:400`, is a refusal and is not retried; anything else is an outage. Checking the token's form at startup was rejected, since the agent must start without a token. `GitHubWithoutTokenIntegrationTest` covers the 400.

## Not covered

The message text may change in a later release; the test would show it. The 401 path was read, not run, because our client always sends the header. Other 4xx answers are still retried. The async client and the SDK's new `modern` client were not checked.
