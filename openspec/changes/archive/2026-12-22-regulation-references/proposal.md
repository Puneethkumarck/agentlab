# Proposal

## Why

The assistant's default variant follows the law's own references from one provision to the next. The corpus holds provisions but not yet which one refers to which, or where a term is defined. Agent ADR-0001 says code reads both from the text, and that nothing it cannot read is dropped silently (issue #248, spec #241).

## What Changes

- The parser reads every reference in an act's text and resolves it to a provision or to a title or chapter, keeps it with the outside act it names, counts it as one to the act's own annexes, or records it as not understood.
- The parser reads the defined terms, with every form the act gives and the provision that defines them.
- The parser keeps the titles and chapters of an act and which articles are in each, because the law refers to them ("this Title").
- References, defined terms and divisions are stored with the corpus. The parser's version changes, so a stored corpus is replaced at the next start.
- A free Gradle task, `:agents:regulation:referenceReport`, writes a committed report: the counts, the text of each reference not understood, and a check by hand of 40 picked at random.

Out of scope: any endpoint, tool or model call that uses the graph (#249), other acts (#251, #252), the word search (#261).

## Capabilities

### New Capabilities
- `regulation-references`: how references and defined terms are read from an act, what each reference becomes, and the report on how well that works.

### Modified Capabilities
- `regulation-corpus`: the stored corpus also holds divisions, references and defined terms.

## Impact

- `agents/regulation`: parser, corpus domain types, one Flyway migration, the repository adapter, test fixtures, `evals/`, one Gradle task, `CONTEXT.md`, README.
- The agent's API does not change.
