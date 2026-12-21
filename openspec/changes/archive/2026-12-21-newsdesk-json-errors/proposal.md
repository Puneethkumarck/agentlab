## Why

The news desk's error handler sets no content type. When a request's `Accept` excludes JSON, Spring cannot write the `ApiError` and answers with its default body. The endpoint does not declare that it produces JSON either, so such a request runs a whole paid digest before it gets its 406 (#157). Research had the same gap, fixed in #134.

## What Changes

- Every error body is JSON, whatever the request accepts.
- A request that does not accept JSON gets 406 with `AGL-NWS-0003` before a run starts.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `newsdesk-digest-api`: "Every error has the shared body" covers requests that do not accept JSON.

## Impact

`agents/newsdesk`: `DigestController`, `DigestExceptionHandler`, `ERRORS.md`. A client that does not accept JSON no longer starts a run.
