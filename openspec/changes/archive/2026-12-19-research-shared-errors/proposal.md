## Why

Research's exception handler names the exceptions it knows and has no catch-all, so a request with another content type, method or path gets Spring's default body, and so does an unexpected exception (#134). The architecture standard asks for one advice that maps every exception to an `ApiError`.

## What Changes

- A request Spring refuses with a 4xx keeps its HTTP status and headers, and gets the shared body with `AGL-RES-0003`.
- Any other exception gets 500 with `AGL-RES-0004` and no detail.
- `ERRORS.md` says so.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `research-api`: "Errors have one shape" covers requests Spring refuses and unexpected failures.

## Impact

`agents/research`: `ResearchExceptionHandler`, `ERRORS.md`. A client that read Spring's default body for these errors now gets `ApiError`.
