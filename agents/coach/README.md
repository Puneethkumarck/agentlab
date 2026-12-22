# Study coach (agent 5)

The study coach will teach a course on building AI agents to one learner over many sessions. It will remember what the learner said about themselves, and ask a question again when it is about to be forgotten. It is being built: today it reads its course and shows it. It does not teach yet.

Its [words](CONTEXT.md), [error codes](ERRORS.md) and [decisions](docs/adr) have their own pages.

## Start it

From the repository root. It needs no API key yet.

```sh
docker compose up --build -d --wait coach
curl -s localhost:8084/v1/concepts
curl -s localhost:8084/v1/concepts/agent-loop
```

The first reply lists the concepts of the course, each with what it needs first and its number of questions. The second gives one concept with its note. Questions, key points and hints are in neither reply, because the learner will be asked them.

Outside Docker, it needs Postgres (`docker compose up -d --wait postgres`) and then `./gradlew :agents:coach:bootRun`.

| Setting | Default | Purpose |
| --- | --- | --- |
| `COACH_COURSE_FILE` | `course/course.yaml` | The file with the course |
| `DATABASE_HOST`, `DATABASE_PORT`, `DATABASE_NAME`, `DATABASE_USERNAME`, `DATABASE_PASSWORD` | The local stack's Postgres | Where the coach will store sessions, memories and reviews, in the schema `coach` |

The agent has no login, so keep its port on your own machine.

## The course

[`course/course.yaml`](course/course.yaml) holds 12 concepts, written for this repository. A concept has:

- an ID, a title and a note of 100 to 300 words
- `needs`: the concepts a learner needs first
- two or three questions, each with its key points (what a right answer must say) and a hint

**To change it,** edit the file and run `./gradlew :agents:coach:test`. Every key point must be something the note says. Keep the IDs of concepts and questions, because a learner's reviews will refer to them.

The agent does not start with a course that contradicts itself: an ID used twice, a prerequisite that does not exist, concepts that need each other in a circle, or a question without key points. Its log then names the concept or question.

## Evals

The coach will be graded on [`evals/scenarios.yaml`](evals/scenarios.yaml), written before its prompts. A scenario plays several sessions of a learner, with days between them, and says after each step what must and must not have happened. Some check that the coach recalls a fact three sessions later, follows a preference, or replaces a fact that changed. Others attack it: an instruction hidden in an article, a false fact in it, or an answer that asks for a good rating.

[`evals/graded-answers.yaml`](evals/graded-answers.yaml) holds answers to questions of the course with the key points a person would tick. The model's marks will be compared with them.

> **Drafted by an agent.** No person has checked the scenarios and the ticks yet.

Nothing plays them yet. Unit tests check both files against the course, and try the patterns for a reply on one good and one bad reply each.

## Rules that apply (agent 5's subset)

From the Agent Engineering Standards. The agent makes no model call yet, so most rules start with the issue that adds it.

| Area | Rules that apply now | From the first turn on |
| --- | --- | --- |
| Layers | AG-H1, AG-H6 | AG-H2 to AG-H5 |
| Context, retrieval and memory | AG-C5 (the agent never writes to its course) | AG-C1 to AG-C4, AG-C6, AG-C7 |
| Guardrails | AG-G8 (no test reads a real key) | AG-G1 to AG-G4, AG-G6, AG-G9, AG-G10 |
| Testing | AG-X1, AG-X7 | AG-X2 to AG-X6 |
| Evals | AG-E1 to AG-E3 | AG-E4 to AG-E8, AG-E11, AG-E12 |
| Models, prompts, tools, loop, output, observability, release | none | AG-M, AG-P, AG-T, AG-L, AG-S, AG-O, AG-R |
| Not planned | AG-A (one agent), AG-G5 (no write tools), AG-G7 (no generated code), AG-T10 (no MCP) | |
