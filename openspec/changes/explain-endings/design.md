# Design: explain every ending without an answer

## Decisions

- **The list of error codes is the source.** A unit test takes the codes from the table in `ERRORS.md`, so a new code fails the fast gate until it has a sentence. The file is an input of that Gradle task; otherwise an earlier result would be reused.
- **An ending the page does not know is still an ending.** A new code comes with a new outcome, so the page accepts any outcome with a code. The browser tests go on reading every reply strictly.
- **The sentence holds the code,** and one component turns a code into a link to its explanation. The link opens a new tab, because leaving the page loses the question and an answer that was paid for.
- **Codes for saved runs have sentences too,** although the page sends no `savedRunId`, so that the test needs no list of exceptions.
- **Only what may have cost money says so.** The agent refuses `AGL-REG-0003`, `0200`, `0201` and `0202` before a model call.
