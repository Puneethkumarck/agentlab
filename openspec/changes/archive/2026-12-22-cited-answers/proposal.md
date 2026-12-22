# Proposal: cited answers

## Why

The regulation assistant finds provisions but does not answer. A person wants one answer in which every claim points to the exact provision that says so, or a "not found" that names what is missing (issue #246, spec #241).

## What Changes

- `POST /v1/questions` takes a question and, if wanted, the acts to use, and returns a typed run result.
- The model searches provisions and reads them in the platform's framework loop, as often as the run budget allows. This is the variant "loop with search" of agent ADR-0002; the graph tools come with #249.
- Code decides what may be cited: only provisions the run gave the model in full before it answered. One repair, then an invalid answer.
- Code writes the pinpoint, the provision's text, the act's version date and the notice that this is not legal advice.
- A long provision is returned in parts, and each result names the other parts.
- The agent now needs an Anthropic API key to answer. It still starts, lists acts and searches without one.

## Capabilities

### New Capabilities

- `regulation-answers`: asking a question, the lookups the model can make, what can be cited, and how a run can end.

### Modified Capabilities

None. The search endpoint and the corpus keep their requirements.

## Impact

- `agents/regulation`: a domain package for answers, an engine in infrastructure, prompts, settings, error codes, the README, the rules table and a threat model.
- New dependency: Spring AI's Anthropic starter. No other provider: the agent pins Claude models only, as the team Slack agent does.
- `compose.yaml`: the service gets `ANTHROPIC_API_KEY`.
- No migration: the stored corpus already holds all that is needed.
