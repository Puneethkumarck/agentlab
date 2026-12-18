# WireMock: a proxied request carries Apache HttpClient's User-Agent, even one set in `additionalProxyRequestHeaders`

## Summary

When WireMock proxies a request (`aResponse().proxiedFrom(...)`), it drops the client's `User-Agent` header, and the upstream receives `Apache-HttpClient/<version> (Java/<version>)` instead. A `User-Agent` given explicitly with `additionalProxyRequestHeaders` is dropped the same way. APIs that require an identifying User-Agent (Wikimedia's API answers 403 with "Please set a user-agent and respect our robot policy") therefore reject every proxied call, and nothing on the stub says why.

## Versions

| Component | Version |
| --- | --- |
| `org.wiremock:wiremock-standalone` | 3.13.2 (source read), 3.13.3 (reproduced) |
| Apache HttpClient (shaded) | 5.6.6 |
| Java | 23 and 25 |
| Call path | `WireMockServer` in-process and the standalone JAR, plain HTTP and HTTPS upstreams |

## What the input is

A proxy stub, for example:

```json
{"request": {"method": "ANY", "urlPathPattern": "/wikipedia/.*"},
 "response": {"proxyBaseUrl": "https://en.wikipedia.org", "proxyUrlPrefixToRemove": "/wikipedia",
              "additionalProxyRequestHeaders": {"User-Agent": "MyBot/1.0 (https://example.org)"}}}
```

and a client request carrying `User-Agent: MyBot/1.0 (https://example.org)`.

## What the library does with it

`ProxyResponseRenderer.addRequestHeaders` copies the client's headers and then the `additionalProxyRequestHeaders` onto the outgoing request. `ApacheBackedHttpClient.createApacheRequest` then filters every header whose name is in `HttpClient.FORBIDDEN_REQUEST_HEADERS`, which lists `user-agent` beside `transfer-encoding`, `content-length`, `connection` and `upgrade`. It keeps `user-agent` only when `Options.shouldPreserveUserAgentProxyHeader()` is true (`WireMockConfiguration.preserveUserAgentProxyHeader(true)`, standalone flag `--preserve-user-agent-proxy-header`, default false). Apache HttpClient then adds its own default.

| | Expected | Actual |
| --- | --- | --- |
| Client's `User-Agent` | forwarded, as other end-to-end headers are | replaced by `Apache-HttpClient/5.6.6 (Java/…)` |
| `User-Agent` in `additionalProxyRequestHeaders` | sent, since the stub asks for it explicitly | replaced the same way |

## How to reproduce

Start the standalone JAR with the stub above on port 18999 and a listener as upstream (`nc -l 18998`, with a proxy stub whose `proxyBaseUrl` is `http://localhost:18998`). `curl -A "MyBot/1.0 (x)" http://localhost:18999/<path>` arrives at the listener with `User-Agent: Apache-HttpClient/5.6.6 (Java/23.0.1)`. With `--preserve-user-agent-proxy-header` it arrives with `MyBot/1.0 (x)`, and the Wikipedia stub answers 200 in place of 403.

## Impact

A proxy in front of an API with a User-Agent policy fails on every call. The failure shows as the upstream's 403, not as anything about WireMock. In our case, an eval whose Wikipedia calls went through a WireMock proxy ended every Wikipedia question "not found".

## Suggested fix

Two changes, either of which would have saved the debugging:

1. Honour a `User-Agent` set in `additionalProxyRequestHeaders`: the stub's author asked for it by name.
2. Document `preserveUserAgentProxyHeader` on the proxying page, beside `preserveHostHeader`, or default it to true for proxy stubs, since a proxy that rewrites the client's identity surprises its users.

## Workaround in use

`EvalWikipedia` builds its server with `options().dynamicPort().preserveUserAgentProxyHeader(true)`. `EvalWikipediaTest` proxies to a stand-in upstream WireMock and asserts the client's User-Agent arrives there.

## Not covered

`AnthropicRecordingProxy` (`platform-test`) proxies the Anthropic API without the option. That API accepts any User-Agent today, so it is left as it is. Not checked: WireMock 4 betas, and the Jetty 11 / non-Apache client options.
