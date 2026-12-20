## Why

A flow, or how parts connect, is easier to see than to read (#172). The owner decided on 2026-12-20 to build this now.

## What Changes

- The model may add a diagram to `final_answer`, as data: names of boxes, and arrows between them. Code checks it, draws it as a PNG and uploads it to the thread of the question, after the answer.
- The answer does not depend on it: when the drawing or the upload fails, the answer is already there.
- The Slack app needs the bot scope `files:write`.
- ADR-0007 of the agent allows this second post in the same thread.
- System prompt v9. The paid answer eval measures it, and the model replies are recorded again.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `repodesk-answers`: adds diagrams, and their checks.
- `repodesk-slack-mentions`: a picture may follow the one reply.

## Impact

`agents/repodesk`: `final_answer`, `AnswerValidator`, `QuestionReplier`, a new drawing adapter, the Slack client, the system prompt, the evals' saved answers, an ADR, the glossary and the README. The owner adds the scope and reinstalls the Slack app.
