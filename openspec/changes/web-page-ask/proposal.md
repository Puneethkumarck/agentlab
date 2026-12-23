# Proposal: ask a question on the page

## Why

The page can list and search the law, but asking still needs a command line (spec #355, stories 1 to 17 and 37). A question costs money, so the page must never send one that nobody asked for.

## What Changes

- The page gets a question box with a choice of acts, and says that each question costs money.
- While the agent works, the page shows the time passed, how long it usually takes, and that closing the page may not stop the cost.
- Each claim of the answer stands beside the words of the provisions it cites, followed by the acts cited, the notice and the run's ID.
- An ending without an answer, and a failure, get a general sentence with the code. #360 gives each its own.
- The browser tests script the model for each question, and can start an agent of their own when the model has to fail.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `regulation-web-page`: requirements for asking, for sending a question once, for the answer and for keeping questions private.

## Impact

- **Code:** the page's folder and the tests' launcher. The agent itself does not change.
