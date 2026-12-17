# Upstream reports

An **upstream report** records a defect or limitation found in a third-party library, SDK or API (Spring AI, the Anthropic SDK, a public data API): behaviour that differs from its docs, drops data, or forces a workaround here. Each one is written so the owner can send it to that project's maintainers as it stands, as an issue or a mail.

`/issue-to-pr` writes one in step 5 whenever a run finds such a defect. Its learnings entry, which says what to do in this repo, points to the report.

## File

`docs/upstream/<library>-<topic>.md`, kebab-case, for example `spring-ai-anthropic-empty-refusal.md`. When a report on the same defect exists, update it rather than adding a second one. When a library release fixes the defect, note the fixed version in the report, remove the workaround in a later issue, and then delete the report.

## Form

Write for the library's maintainers, who know their code and not ours. Leave out names of people, keys and anything about the owner. Each report has these sections:

1. **Title**: the library and the visible symptom, in one line.
2. **Summary**: what goes wrong and why it matters, in two or three sentences.
3. **Versions**: a table of the library, its transitive SDKs, Spring Boot and Java, and the call path (blocking or streaming).
4. **What the input is**: the request or response that triggers it, quoted from the provider's docs or a recorded response, with a link.
5. **What the library does with it**: the code path, from source or bytecode, with class and method names, and an expected-versus-actual table.
6. **How to reproduce**: the smallest stub and call that shows it.
7. **Impact**: what an application cannot do, or gets wrong, because of it.
8. **Suggested fix**: the change in the library that would remove it.
9. **Workaround in use**: what this repo does instead, with its code, the alternatives rejected, and the tests that cover it.
10. **Not covered**: what the workaround leaves open, and which part of that is our own bug rather than the library's.

Say what was not checked (another call path, another version) rather than guessing. Every claim about the library's behaviour rests on its code, its docs or a test run.
