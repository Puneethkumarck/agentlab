# A web page, served by the agent itself

The regulation assistant gets a web page for one person on their own machine: ask a question, read the answer beside the law it cites, search the provisions, and see which acts are held. The owner asked for Claude's recommended answers, reviewed by the advisor.

- **One address.** The page lives in `agents/regulation/web` and is packed into the agent's jar, so there is one container and no CORS. It is not a Gradle module, because the root build applies the Java conventions to every module. The agent's build runs its tools as `Exec` tasks. Only the jar needs the built page, so Java tests run without Node.
- **React 19, TypeScript 7 and Vite 8, as a single-page app.** A framework with a server of its own would add a second server to a page that needs none. There is no router: the three views are one page, and an unknown path under `/v1` stays a 404 with `AGL-REG-0003`.
- **The API's shapes are written by hand as Zod schemas,** and tests check them against the real agent's replies. `openapi-typescript` is in maintenance mode and does not accept TypeScript 7, and a generated description would not show the error replies or `Retry-After` unless we annotated them. Three endpoints do not justify that.
- **A question is sent once.** It costs money, so it is a mutation, never a query that a library may send again. Only `AGL-REG-0203` is retried without a click, since the agent refuses it before any model call.
- **Integration tests use the real agent.** Playwright drives the page against the agent with a real Postgres and a scripted model. The command that starts the agent removes the API key, and the agent's stand-in refuses to start when it finds one: Playwright passes on its own environment, so leaving a key out of its `env` setting is not enough. This holds for every provider key the build knows. The tests check that the scripted model was the one asked.
- **Questions stay off the disk and out of the address bar.** They are in no URL and no browser storage. Model text and law text are shown as text, never as HTML. A content security policy allows only the page's own files and forbids framing, because a click can cost money.

Saved runs stay out: they are not offered over HTTP, because the agent has no login (ADR-0004).

Oxlint checks the code, because `typescript-eslint` does not accept TypeScript 7 yet. The tools run on Node 26, the latest LTS, pinned in the project, and no machine needs a Node of its own. The build downloads pnpm's standalone program at a pinned version and checksum, and pnpm downloads Node. The same holds for the image's build stage, which has only a JDK, and for CI. React Compiler is left out, because it needs either an experimental port or Babel, and a page this small gains little from it.

A trial on 23 December 2026 ran these tools together. A small page built with them got its answer from the real agent, with a real Postgres and a scripted model, in three runs out of three, and pnpm's standalone program installed and built it with no Node on the path. The trial did not cover the jar, the image, or the agent sending the content security policy itself; the first ticket has to prove those.

The rules for writing and testing the page are in [`docs/frontend`](../../../../docs/frontend/coding-standards.md).
