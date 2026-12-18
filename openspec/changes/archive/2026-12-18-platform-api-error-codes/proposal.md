## Why

Research numbers its API error codes itself (`ErrorCodes`, `AGL-RES-0001`–`0011`). Yet all eleven name conditions every agent's API reports the same way: four request and model errors, and the seven failed run outcomes. Without a shared catalog the next agent would number them afresh, and the same condition would get a different code in each agent (#50, parent #1).

## What Changes

- `platform-core`'s Spring-free `run` package gains `ApiErrorCodes`, built from an agent prefix. It gives invalid answer (1), model unavailable (2), invalid request (3) and internal error (4), a code for every `RunOutcome` (`ANSWERED` has none), and `code(n)` for an agent's own codes, which start at 200; 1–99 are reserved for shared conditions and 101–199 are the tool error codes.
- Research's `ErrorCodes` takes its constants from the catalog with prefix `RES`, and `ResearchMapper` takes a stopped run's code from it. Research's tool error codes use the same prefix constant, `ErrorPrefix.RESEARCH`, in `domain.research`, which both the application and infrastructure layers may read.
- Research's API returns the same codes as today.

## Capabilities

### New Capabilities

- `platform-api-error-codes`: the shared catalog of API error codes.

### Modified Capabilities

None. Research's API requirements name the same codes.

## Impact

- `platform-core`: `ApiErrorCodes` and its unit test.
- `agents/research`: `ErrorCodes` and `ResearchMapper` use the catalog; new `domain.research.ErrorPrefix`; `ResearchToolErrors` reads the prefix from it; `ErrorCodesTest` moves its range cases to the platform test. Research's `ERRORS.md` is unchanged; `ToolErrorsDocumentedTest`, renamed `ErrorCodesDocumentedTest`, now checks the API codes against it too. Both catalogs format with `Locale.ROOT`.
- No API, OpenAPI or `ApiError` change; the exception handler and mapper stay in the agent.
