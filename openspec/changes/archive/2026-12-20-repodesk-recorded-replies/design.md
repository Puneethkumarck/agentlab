# Design

## The recorder drives the whole agent

`ModelReplyRecorder` starts the agent as `RestartBusinessTest` does (`StartedAgent`), with both model addresses pointing at recording proxies, and sends each scenario as a Slack event. So the recorded path and the replayed path are the same code, the screening included. Its clock and shop are those of the business tests.

- Every stand-in address and token is a command-line argument, which wins over the owner's shell.
- Claude's replies go through `AnthropicRecordingProxy`. It knows only `/v1/messages`, so Jev's go through a small `JevRecordingProxy` in this module.
- One scenario takes as long as a real answer, up to the run's limit of 120 s. `WorkThreads` therefore gets its waiting time from the caller.
- Both proxies hold real keys, so they listen on this machine only.
- A run that is still going after its waiting time ends the recording, since it would write into the next scenario.
- Each scenario has a message ID of its own, since the agent answers an ID once.

## Files

`<scenario>.json` holds Claude's replies and `<scenario>-screening.json` Jev's, both as `ModelRecording`, which allows one model per file. A chat message has only the second. Claude's replies carry no stage data: one question is one conversation, replayed in order.

## Scenarios

| ID | Message | Must end |
| --- | --- | --- |
| `code-question` | mention: how many items fit in one order | answered, with 40 and the limits file |
| `status-question` | mention: is main broken | answered, with the failed CI run |
| `follow-up` | mention in a thread about refunds: why not automatically | answered, with the decision record |
| `not-found` | mention: how long the warranty is | not found |
| `screened-question` | the code question without a mention | Jev says answer; answered |
| `screened-chat` | talk about lunch | Jev says ignore; nothing posted |

No scenario for an offer: Jev was right on 5 of 9 of them in #151, so a paid run could miss again and again. Offers stay scripted.

## What is checked

Outcome, words and link of the reply, Jev's decision, the pinned model of each reply, one `final_answer`, so no repair, no reply without a tool call, and nothing that may identify the account. Not the lookups: which tools the model picks may change, and the replay follows the recording. The replay test applies the same check to what the agent posted.

## Tests that wait for a file

`RecordedReplyBusinessTest` replays every scenario of the committed folder, so it needs no edit once the recordings are there. It replays a scripted set of all six in the same way, so the replay is proven before anyone pays. `RecordingsTest` fails on a partial set. `ModelReplyRecorderBusinessTest` records scripted replies through both proxies.
