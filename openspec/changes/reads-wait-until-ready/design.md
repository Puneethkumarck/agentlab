## Context

The question handler reads the application's readiness itself. The search controller calls the domain service `ProvisionLookup` directly, which the engine uses too, also outside the web server.

## Goals / Non-Goals

**Goals:** one check and one reply for all three endpoints.

**Non-Goals:** the health endpoints, which must answer while the laws load.

## Decisions

**A class `CorpusReadiness` holds the check,** and the handlers of questions, searches and acts call it. An interceptor over `/v1` was rejected: it would come before the validation of the fields and tell a blank question to try again.

**Searches get a handler of their own.** The check cannot sit in `ProvisionLookup`, because a domain service knows nothing of the application's state.

**What needs the laws or the embedding model is judged after the check:** an act that is not held, and a search longer than the model reads. Both get the 503 first and their 400 on the next try.

## Risks / Trade-offs

- A client that listed the acts as a sign of life gets a 503 for the first seconds. The readiness endpoint is there for that.
