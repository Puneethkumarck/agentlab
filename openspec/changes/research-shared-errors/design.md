## Context

The news desk's `DigestExceptionHandler.anyOther` already does this.

## Goals / Non-Goals

**Goals:** the same behaviour in research. **Non-Goals:** one shared handler in the platform; the two agents' `ApiError` types are their own.

## Decisions

**D1. One handler for `Exception`.** An exception that is an `ErrorResponse` with a 4xx status is the client's mistake: it keeps its status and headers (such as `Allow`), and is logged at info. Everything else is a 500 logged with its stack trace.

**D2. The `InternalException` handler goes.** The catch-all gives the same answer and log.

## Risks / Trade-offs

- [The message of a refused request is only the status' reason phrase] → no framework detail reaches the client; the log has it.
