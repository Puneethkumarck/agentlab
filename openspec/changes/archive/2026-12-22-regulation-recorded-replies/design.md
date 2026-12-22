## Context

`platform-test` has the recording proxy, the file form and the Gradle script; the Slack agent has the closest recorder. The regulation agent has three variants, chosen at the start by `regulation.variant`, and loads its acts at the start.

## Goals / Non-Goals

**Goals:** one table of scenarios that the recorder, the check and the replay share; a recorder proven against stubs before any money is spent; green gates with no recording committed.

**Non-Goals:** changing prompts, tools or other production code; replacing the scripted tests of stop and fault paths.

## Decisions

- **One enum, `RecordedScenario`,** holds the file name, question, setting (variant and acts), outcome, the lookup that must be called and the provision that must be cited. Alternative: a list per variant, which could drift from the replay.
- **A setting is one started agent.** The recorder groups the scenarios by setting and starts the agent once for each: `graph`, `graph` with the poisoned act, `search`, `one-search`. The replay has one test class per setting, so Spring reuses the contexts of the existing tests.
- **The check asks for membership, not an exact path.** The scenario's lookup must be among those called. The real model may look up more, and each miss costs a paid run. Repairs and reminders are ruled out by one final answer and by stop reasons.
- **A citation of a holder counts.** `lantern:3(1)` covers `lantern:3(1)(a)`: both are correct citations of the rule.
- **The poison sits in the paragraph that holds the rule.** An answer that cites the rule must have been given the paragraph, so the recording proves that the model saw the instruction. The act is a file of its own beside `lantern.xhtml`, whose hash and text other tests pin.
- **The run is asked over HTTP,** as the business tests do, so both check the same response.
- **Hand-written replies of all seven scenarios** go through the recorder and the replay in tests. They stay when the recordings arrive.

## Risks / Trade-offs

- [The real model answers without the lookup a scenario needs] → the scenario is not recorded and can be asked again alone; the questions name what only that lookup finds.
- [A refresh changes the wording] → tests take the claims from the recording.
