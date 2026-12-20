## Why

An answer about several things with the same fields, such as open issues and who they wait for, is hard to read as sentences or as a list (#171).

## What Changes

- The model may add a table to `final_answer`, as data: column names and rows of plain text. Code builds Slack's table block.
- Code checks the table: 2 to 4 columns, 3 to 10 rows, at most 80 words, and the same checks as the text. A table that breaks them gets the one repair.
- The message also holds the whole answer as text, the table included, for notifications and screen readers. When Slack refuses the table, that text is the answer.
- System prompt v8. The paid answer eval measures it, and the model replies are recorded again when they no longer fit.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `repodesk-answers`: adds tables, and their checks.

## Impact

`agents/repodesk`: `final_answer`, `AnswerValidator`, the reply and its Slack message, the system prompt, the evals' reading of an answer, the glossary and the README.
