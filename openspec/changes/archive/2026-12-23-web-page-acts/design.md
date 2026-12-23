# Design: the agent serves a page that lists its acts

## Context

ADR-0006 and the two front-end standards settle the tools and rules. Spring Boot serves files under `static/` on the class path and `index.html` at `/`, so the agent needs no new Java code. An unknown path stays a 404 with `AGL-REG-0003`, since nothing forwards unknown paths to the page.

## Goals / Non-Goals

**Goals:** one view through every part of the build, and a browser test of what ships.

**Non-Goals:** the security headers (#357), the wait while the laws load (#358), the sweep over small screens (#361), the development server and version updates (#362).

## Decisions

- **Gradle runs the tools as `Exec` tasks from a build file of their own** (`web.gradle`). The Node Gradle plugin is not used: pnpm already pins and downloads Node, and the plugin would add a second way.
- **pnpm comes from its GitHub release, checked against a SHA-256 in the build,** and is kept in the Gradle user home, so all worktrees share it. A Maven-style repository for it was the alternative; it would touch the repositories of every module.
- **Only `bootJar` depends on the built page.** It copies it into the jar under the class path's `static/`. `processResources` stays as it is, so no `Test` task needs Node. The fast gate still runs the page's own checks.
- **The browser test runs the built jar.** The launcher (a Java `main` in the test fixtures) starts WireMock and Postgres, then `java -jar` with the settings that the business tests use for the model, the database, the port and the acts, and prints both addresses once the agent is ready. Playwright starts the launcher and waits for that line. Running the agent inside the launcher's own class path was the alternative; it would not prove the jar.
- **The launcher owns what it starts.** It stops the jar and the containers when it is told to stop, and ends with an error when the jar ends by itself, when the agent does not get ready, or when the program that started it is gone. The jar runs under a small shell script that stops it as soon as the launcher is gone, even when the launcher was killed.
- **Keys:** Playwright adds its own environment to a server it starts, so the start command removes the three provider keys that the build knows with `env -u`. The launcher checks again and refuses. Gradle replaces real keys with made-up ones before it starts Playwright, so every run proves the removal.
- **The agent listens on 127.0.0.1 only and sends no telemetry** while it is tested. Neither changes what the page receives.
- **Reading a reply:** one function fetches, reads the body as `unknown` and passes it through a Zod schema. Its result is a value or a typed failure: unreachable, refused with a code, or not understood. The strict form of the schema is used by the browser test only: a person should not lose the page because the agent gained a field.
- **The list of acts** is a query with `retry: false`, `staleTime: Infinity` and no refetch, since the acts change only when the agent restarts.

- **The page is never served from a browser's store unasked.** A reproducible jar dates every file 1980; a browser would keep the page for years. The files are fetched again on each visit, which is about 350 kB from the agent on the same network.

## Risks / Trade-offs

- `make fast` needs the network once per version → the tools are cached in the user's home, and Gradle skips tasks whose inputs have not changed.
- Chromium needs system libraries on Linux → CI runs on GitHub's Ubuntu image, which has a browser and so its libraries. The pull request's own run proves it.
- Node 26 needs `libatomic1` on Linux → the image's build stage installs it; the image that runs has neither.
- The image build now needs GitHub, nodejs.org and npm → it needed Maven Central already. The versions and checksums are pinned.
