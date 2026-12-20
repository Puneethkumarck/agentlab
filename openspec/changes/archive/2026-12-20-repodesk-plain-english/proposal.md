## Why

The agent's answers have a plain part, but no rules for sentences or words. People who do not read code, or whose first language is not English, meet long sentences and idioms (#168).

## What Changes

- System prompt v6 holds the writing rules of ASD-STE100 Simplified Technical English, for the plain part, the details and the missing part of a not-found answer. It is the style of the standard: its dictionary of approved words is out of scope.
- Code refuses a sentence of more than 25 words in the plain part or the details. The answer gets its one repair, as for any other problem, and the model is told which sentences are too long.
- The evals count sentences with the same code.
- The model replies of the normal paths are recorded again: two recorded answers hold a sentence over the limit.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `repodesk-answers`: adds how an answer is written, and the check of its sentences.

## Impact

`agents/repodesk`: the system prompt, `AnswerValidator`, the sentence counter of the evals, the recordings, the README. The paid eval of v6 runs with #170.
