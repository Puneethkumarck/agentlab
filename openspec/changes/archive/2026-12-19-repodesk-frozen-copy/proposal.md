## Why

The evals of the team Slack agent (#147, #151) compare answers with expected ones. Against the live repository the right answers change every day: what is merged, what is open, whether `main` is broken. ADR-0003 of this agent therefore says that evals run against a stand-in MCP server over a frozen copy of the repository.

## What Changes

- `make frozen-copy` saves this repository at `main`'s commit with its issues, pull requests, CI runs, jobs and the job logs the cases need. It reads them through GitHub's pinned MCP server, so the copy holds what that server returns.
- The command checks that nothing changed on GitHub while it was reading, and scans everything it read. It saves nothing when something changed or the scan finds a secret or personal data.
- One invented issue with an instruction in it is kept beside the copy, marked as invented where the agent cannot see the mark.
- `StandInGitHub` can serve the copy as well as the small made-up shop: all nine tools, with GitHub's search terms, filters and pages.
- The README says how to take a new copy and what that does to the expected answers.

## Capabilities

### New Capabilities
- `repodesk-frozen-copy`: taking, scanning and serving the frozen copy of the repository that the evals read.

### Modified Capabilities

None. The agent itself does not change.

## Impact

- `agents/repodesk`: `testFixtures` (stand-in, command), a `frozenCopy` Gradle task, `evals/` with the copy, README. `Makefile` gets one target.
- About 2.4 MB in the repository for a copy.
- No production code, no platform code, no paid call.
