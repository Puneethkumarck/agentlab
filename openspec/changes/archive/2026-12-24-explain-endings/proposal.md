# Proposal: explain every ending without an answer

## Why

When a question gets no answer, the page shows a code. A person has to look it up to learn why and what to do (spec #355, stories 18 to 22 and 49).

## What Changes

- Every code a caller can see gets a sentence of its own that says why and what to do.
- "Not found" names the missing part, and the outside act when that is why.
- A code is a link to its explanation. An unknown code gets the general sentence.
- When both models fail, the page says so and shows the run's ID.
- A test reads the list of error codes and fails when a code has no sentence.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `regulation-web-page`: a requirement for the sentences.

## Impact

- **Code:** the page and one input of its unit test task. The agent does not change.
