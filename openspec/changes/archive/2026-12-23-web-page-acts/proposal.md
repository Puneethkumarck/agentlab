# Proposal: the agent serves a page that lists its acts

## Why

The regulation assistant can only be used with a command-line client (spec #355). This change brings the thinnest web page that goes through the whole build: the jar, the image, both gates, CI, and a browser test against the real agent. The later tickets then only add views. The trial behind ADR-0006 left exactly these parts unproven.

## What Changes

- The agent serves a page at its own address. It lists the acts as `GET /v1/acts` returns them, with the agent's notice.
- The module's build gets the page's tools: a pinned pnpm, which brings a pinned Node. The built page is packed into the jar, and so into the image.
- `make fast` also checks the page's types, lint, format, unused code and unit tests. `make check` also runs its component tests with coverage, and a browser test against the built jar.
- A launcher for tests starts a scripted model and a Postgres, and runs the built jar against them. It refuses to start when it finds a provider key.

## Capabilities

### New Capabilities

- `regulation-web-page`: what a person sees on the regulation assistant's page, and how the page is served, built and tested.

### Modified Capabilities

None. The gates in `ci-gates` keep their requirements; they run more.

## Impact

- **Code:** a new folder `agents/regulation/web`, a build file for it beside the module's `build.gradle`, and the launcher in the module's test fixtures.
- **Image and CI:** `.dockerignore` leaves out `node_modules`. The build downloads pnpm from GitHub, Node from nodejs.org, packages from npm, and Chromium for the browser tests from Playwright's site.
- **API:** unchanged. The security headers follow in #357.
