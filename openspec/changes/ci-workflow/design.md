# Design

## Context

The repo is a Gradle 9 monorepo on Java 25 with no sources yet. `make fast` maps to `./gradlew fast` and `make check` to `./gradlew check`. The build's toolchain block asks for Java 25, with the foojay resolver as fallback. Integration tests will use Testcontainers, so the full gate needs Docker. Every `Test` task already blanks `ANTHROPIC_API_KEY`.

## Goals / Non-Goals

**Goals:**
- One workflow, two jobs, chosen by event: `fast` on `push`, `check` on `pull_request` to `main`.
- Least privilege: `permissions: contents: read`, no secrets.

**Non-Goals:**
- Paid evals (a later key-gated task, AG-E12).
- Branch protection rules (set in GitHub settings, not in the repo).
- Caching beyond what `setup-gradle` gives by default.

## Decisions

- **One workflow named `check`, file `check.yml`.** The harness command `gh run list --workflow check` resolves either the name or the file name; using both removes doubt. Alternative: two workflows (`fast`, `check`). Rejected: the harness reads one workflow, and the issue asks for one.
- **Job chosen with `if: github.event_name`.** A push to a pull request branch runs `fast`, and the pull request event runs `check`. Running both is acceptable: `fast` is cheap, and `check` is the merge gate.
- **JDK from `actions/setup-java` (Temurin 25).** Faster and more predictable than foojay downloading a JDK inside Gradle. `JAVA_HOME` is picked up through `org.gradle.java.installations.fromEnv`.
- **`gradle/actions/setup-gradle`** for the wrapper and the Gradle cache. Cache writes only from `main` (the action's default), so branches do not pollute it.
- **Key guard as a step.** A first step fails when `ANTHROPIC_API_KEY` is non-empty, so a later edit that adds the key is caught in the run itself. "Absent" means the workflow never sets it; the guard proves it.
- **Actions pinned by major tag** (`@v7`, `@v6`). The standards set no pinning rule; first-party and Gradle-owned actions by tag keep upgrades simple.
- **`concurrency` per workflow and ref, cancel in progress**, so a quick second push does not queue a stale run.

## Risks / Trade-offs

- [Root Spotless (`*.yml`, `*.md`, `*.gradle`) runs in `check`, not in `fast`] → run `./gradlew spotlessCheck` locally after writing the workflow; the full gate on the pull request also covers it.
- [Coverage verification with no execution data on empty modules] → the full gate on this pull request shows whether it passes; a failure is fixed in the build, not by loosening a threshold.
- [Action major versions drift] → upgraded by a later issue when needed.

## Migration Plan

Merge the pull request; the next push to `main` gives the first `main` result. Rollback is deleting the workflow file.
