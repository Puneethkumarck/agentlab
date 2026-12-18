# Proposal

## Why

The first nightly eval smoke run (run 50291222791) logged `Wikipedia rate-limited` 12 times, and the framework loop scored 93.3% in CI against 100% locally. The research agent identifies itself to Wikipedia with a generic `User-Agent` and no contact, which Wikimedia's User-Agent policy treats more strictly. It also retries a 429 as fast as a 5xx and ignores `Retry-After`. A rate limit caused by the runner moves the nightly pass rate for reasons unrelated to the model or the prompt (#75).

## What Changes

- The default `User-Agent` sent to Wikipedia follows Wikimedia's policy form: `<client>/<version> (<contact>)`. It names the project, marks the client as a bot and gives the repository URL as the contact, with no personal email. `WIKIPEDIA_USER_AGENT` still overrides it.
- A 429 from Wikipedia waits for the `Retry-After` it carries, given as delta-seconds or an HTTP-date. Without the header, it backs off longer than a 5xx does. When the server asks for a wait longer than the configured cap, the call fails at once rather than outlasting the run's budget.
- 429s, 5xx responses and timeouts share one bound of 3 attempts per call (AG-M8). Other 4xx responses are not retried.
- The two 429 settings (the fallback delay and the maximum wait) are client settings in `application.yml`.

## Capabilities

### New Capabilities
- `wikipedia-client`: how the research agent talks to the Wikipedia API: identification, retries, and backoff under rate limits.

### Modified Capabilities

None. `research-api`'s Wikipedia tool requirements (results, sources, the error code after retries) do not change.

## Impact

- `agents/research`: `WikipediaAdapter`, `WikipediaServerException`, `ClientProperties.Wikipedia`, `application.yml`, and the Wikipedia adapter integration tests.
- No API, error-code or prompt change. The eval set is not rerun locally, because no prompt, model or tool definition changes (AG-P3). The issue's post-merge eval run records the new warning count.
