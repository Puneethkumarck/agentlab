## Why

Whatever goes wrong, the person who asked the team Slack agent should get one reply that says what to do next (#145). Today every failed run gets the same text, which tells people to ask again even after a refusal. A GitHub outage is told as "I could not find this", which is false. One failed Slack call loses the reply. The agent has no log masking, and the shared rules for secrets miss the two kinds of token this agent itself uses.

## What Changes

- One fixed reply per cause: a limit, an answer without sources, a refusal, a guard, GitHub, the model, the thread, anything else.
- A run that ends without an answer after GitHub failed says that GitHub could not be read.
- A Slack call that fails for a passing reason is tried again. Before a reply is posted again, the agent looks in the thread for it.
- The shared rules find GitHub's fine-grained tokens, Slack's app-level tokens and webhook addresses, and private keys.
- A guard stops an answer that copies the agent's own instructions, and prompt v4 says what never goes into an answer.
- Log lines are masked, and hold no text of a question, a thread, a source or an answer.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `repodesk-answers`: replies per cause, the fallback model, attacks, what the log and the run history hold.
- `repodesk-slack-mentions`: Slack calls that are tried again.
- `guardrails`: more kinds of secrets.
- `platform-tool-errors`: the log of a tool error leaves out its message.

## Impact

`agents/repodesk` and, in `platform-core`, `PiiDetector` and `ToolErrorProcessor`. The other agents mask more kinds of secrets, and their log names a tool error by its code and type only; the message is still in the run history.
