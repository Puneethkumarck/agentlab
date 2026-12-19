# Answers from issues, pull requests and CI runs

## Why

The team Slack agent answers from code and docs only. Much of what a team asks is about live status: what waits on a person, what was merged on a day, whether `main` is broken, how last night's eval went (#143).

## What Changes

- The model gets seven more of GitHub's read-only tools: read, list and search issues, read and search pull requests, list CI runs and the jobs of one, and read job logs.
- Our code sets the repository on each of these calls too, checks each argument that could lead elsewhere, and drops what belongs to another repository.
- Issues, pull requests, CI runs and jobs become sources with links written by code.
- A failed job without a log comes back as just that, so the answer says it cannot see the reason.
- The model is told the date, and where the eval's scores are printed.
- Long lists and logs are cut, and the model is told.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `repodesk-answers`: more tools and sources, live status, missing logs, eval scores, plans not told as done.

## Impact

- `agents/repodesk`: project domain, a second GitHub adapter, tools, prompts v2, settings, stand-in data, README, error codes.
- `compose.yaml`: the tools the server offers.
- `platform-core` is unchanged.
