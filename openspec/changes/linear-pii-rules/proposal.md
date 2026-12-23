# The personal-data rules take time in proportion to the text

## Why

Long text without spaces makes the personal-data guard time out, so a harmless text is refused, and `LongSessionBusinessTest` fails at random in CI (#330). A long dotted domain after an `@` ends in a `StackOverflowError`.

## What Changes

- The email rule starts only at the edge of a run of address characters, or where the last match ended.
- The email rule reads at most 127 labels of a domain, the most DNS allows.
- The check of a credential's value looks for a digit once, not once for each `=` or `:`.

## Capabilities

### Modified Capabilities

- `platform-guardrails`: how long the personal-data rules may take.

## Impact

`PiiDetector` in `platform-core`, which every agent's guard and the masking of logs and traces use. What is found and masked stays the same, except for an address whose domain has more than 127 labels.
