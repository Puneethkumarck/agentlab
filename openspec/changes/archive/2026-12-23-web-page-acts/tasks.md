# Tasks

Each group: tests first, in a commit of their own, then the code that makes them pass.

## 1. Tools

- [x] 1.1 The page's folder with its packages, lockfile and settings for types, lint, format, unused code and tests
- [x] 1.2 Gradle downloads pnpm by version and checksum; a wrong checksum fails and leaves nothing behind
- [x] 1.3 Gradle tasks for install, types, lint, format, unused code and unit tests, joined to the module's `fast`; `make fmt` formats the page
- [x] 1.4 `node_modules` left out of git and of the image's build context, with a test

## 2. The list of acts

- [x] 2.1 Unit tests, then code: reading a reply (value, unreachable, refused, not understood), and which origin may be a link
- [x] 2.2 A shared setup for component tests that fails on an unprepared request, with a test that shows it
- [x] 2.3 Component tests, then code: loading, the list, marks as text, an unsafe origin, the three errors; axe in light and dark for each
- [x] 2.4 Component tests with a coverage threshold joined to the module's `check`

## 3. The page in the jar

- [x] 3.1 The built page packed into the jar; the image built and opened by hand, from a checkout with a Mac's `node_modules`
- [x] 3.2 Tests, then code: the launcher refuses a provider key, prints its addresses, and stops what it started
- [x] 3.3 The browser tests against the built jar: the acts, the strict schema, axe in light and dark, the unknown address; joined to the module's `check`
- [x] 3.4 A run with fake keys in the shell; nothing left running afterwards

## 4. CI and words

- [x] 4.1 CI runs both gates with the page, without a change to the workflow; the pull request's own run shows the full one
- [x] 4.2 The README's table of the code, the harness page's list of gates
