## Context

`ResearchExceptionHandler` and `ResearchController` already do this (#134).

## Goals / Non-Goals

**Goals:** the same behaviour in the news desk. **Non-Goals:** one shared handler in the platform; each agent's `ApiError` type is its own.

## Decisions

**D1. The endpoint declares that it produces JSON.** Spring then refuses another `Accept` while it looks for the handler, before the paid run.

**D2. Both places that build an error response set the content type to JSON.** The refusal of a 4xx sets it after the refusal's own headers, so they cannot replace it.

## Risks / Trade-offs

- [A client that accepts only XML gets a JSON body] → its status is right, and the body says what went wrong.
