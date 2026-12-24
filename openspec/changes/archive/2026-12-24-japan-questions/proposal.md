# Twelve questions on Japan

## Why

The assistant holds Japan's Payment Services Act, but no eval question asks about it. Whether the act is held well is decided by questions written before any run (ADR-0007). #387 measures them.

## What Changes

- Twelve questions with their key: the provisions a right answer must cite, each with a quote and a reason. They cover direct and everyday questions, several provisions, near-misses, an answer that stands in an order not held, a comparison with the EU, a question that names no jurisdiction and one about a jurisdiction not held.
- They form a set of their own, so the comparison of the variants keeps to the 49 questions it was made with.
- The report of what search finds is written again, and the README says what the twelve are.

No question, key or mark held so far changes. No paid call. The owner checks the twelve before the merge.

## Capabilities

### Modified Capabilities

- `regulation-evals`: questions on Japanese law, and a third set beside the first and the harder questions.

## Impact

`agents/regulation`: `evals/`, the eval's test fixtures and their tests, README. No production code.
