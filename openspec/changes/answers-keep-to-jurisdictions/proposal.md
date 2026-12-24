## Why

The assistant holds the law of three jurisdictions, but nothing tells the model which act is whose law, or for which of them to answer (#385). A question about Japan could be answered with an EU rule, and one that names no country for only one of them.

## What Changes

- A new version of the system prompt, for all variants: answer for the jurisdictions a question names; when it names none, for each one whose acts say something about it; and report a country whose law is not held as not found, without another country's rule in its place.
- The list of acts the model gets names the jurisdiction of each (a new version of the question prompt).
- The limit to the acts a question names stays in code. It gets business tests for every variant.
- The README explains both ways to limit a question.

No API field changes, and no paid call. The recorded model replies stay: they replay whatever the prompt says, and the README says they were made with the earlier one. What the new prompt does to the answers is measured in #387.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `regulation-answers`: how the jurisdictions of an answer are chosen; the limit to acts holds in every variant.

## Impact

`agents/regulation`: the prompts and their versions, the line that lists an act, business tests, README. An unfinished saved run starts anew, because its prompt version changed.
