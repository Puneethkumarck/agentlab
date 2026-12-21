## 1. Storage

- [ ] 1.1 The table, by Flyway in a schema of the news desk's own; an integration test lists both owners' tables
- [ ] 1.2 `StoredDigestRepository` and its jOOQ adapter; integration tests for answered, "not found", replacing, other versions and a database that is down

## 2. Engine

- [ ] 2.1 Look up, keep and replace in `WorkflowDigestAdapter`; unit tests for each outcome, the fallback model, a child run on the fallback, `fresh`, and a twin that ends before the claim
- [ ] 2.2 The span of a returned digest

## 3. API

- [ ] 3.1 `stored` and `builtAt` in the body
- [ ] 3.2 Business tests: answered, "not found", a partial day, fallback, `fresh`, a held key, the trace

## 4. Documentation

- [ ] 4.1 README and THREAT-MODEL
