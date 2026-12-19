# One reply in the same thread is the only way out

AG-G2 says that no agent holds private data, untrusted content and an outbound channel together. This agent reads a repository that may be private, and text that anyone may have written. It must also answer, so it cannot do without a way out. We keep the first two and narrow the third until it cannot carry data to an outsider: the agent writes one reply, in the thread where it was asked, to people who are already in that channel.

Code holds that line, not the prompt. The model has read tools only, and its calls reach the configured repository alone. A link in the reply goes only to something read in the same run. Slack makes no links or previews of its own. A secret or personal data stops the reply.

## Considered options

- **Leave out untrusted content.** Issues, comments and CI logs are what the team asks about. Rejected.
- **A person approves each reply.** Safe, but then the person could have looked it up. Rejected for answers.

## Consequences

- Everyone in the channel can ask about everything the agent's GitHub token can read. Who is in the channel decides who may know.
- A new way out, such as a direct message, another channel, a write to GitHub or a fetched address, breaks this decision and needs a new one.
