## Why

Every answer has the same details: files, settings and values. Someone who asks whether a feature is done, or how something works, gets names from the code they did not ask for (#170). The owner replaced the decision that all answers have the same shape on 2026-12-19.

## What Changes

- The model names the kind of answer in `final_answer`: status, problem, code or explanation. The details fit that kind.
- The kind follows from the question, never from a guess at who asks. What the person asks for, such as "explain simply", wins over the kind.
- Code refuses an answer without a known kind, with the one repair.
- The kind is in the run's trace.
- System prompt v7. The model replies are recorded again, and the paid answer eval measures v7, with the writing rules of #168.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `repodesk-answers`: adds the kinds of answers, and the kind in the trace.

## Impact

`agents/repodesk`: the system prompt, the arguments of `final_answer`, `AnswerValidator`, the trace, the recordings, the eval results, the glossary and the README.
