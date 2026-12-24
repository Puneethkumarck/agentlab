# Proposal: the README shows the page and how to work on it

## Why

The page is built, but nothing tells a reader how to open it, what it looks like or what a question costs (spec #355, stories 43, 51 and 52). A developer has to build the jar to see a change. pnpm is the only tool of the page that no dependency update reaches.

## What Changes

- One command starts the page's development server, which passes API calls on to a running agent.
- A second command starts the browser tests' agent for use by hand. Its scripted model answers every question with the same sample, so trying the page costs nothing.
- Renovate also updates the pinned pnpm, with its checksum for each platform.
- The assistant's README shows the page and how to work on it. The main README names it.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `regulation-web-page`: requirements for working on the page, for keeping its tools up to date and for what the README tells.

## Impact

- **Code:** the page's Vite settings, two Gradle tasks, the tests' launcher and Renovate's settings. The agent does not change.
