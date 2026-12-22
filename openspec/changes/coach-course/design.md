# Design

## Context

The module follows agent 4's skeleton (#243). `agents/coach/CONTEXT.md` fixes the words.

## Decisions

- **One YAML file** (`agents/coach/course/course.yaml`), copied into the image beside the jar. YAML because the notes are prose of several paragraphs, which a person must be able to read and edit. `coach.course.file` (`COACH_COURSE_FILE`) moves it.
- **The course lives in memory, not in Postgres.** It is a few dozen kilobytes and changes only with a new image. Later tables refer to a question or concept by its ID, so an ID is lower-case letters, digits and hyphens, and a question's ID is unique in the whole course, not only in its concept.
- **The domain checks the course.** `Course` cannot be made from concepts that contradict each other, so no other code has to ask. The reader only turns the file into those records, and refuses a field it does not know, because a misspelt `needs` would otherwise be a concept without prerequisites. What the file leaves out reaches the domain as empty, so the domain can name the concept or question that lacks it. The reader reports the file and the line; the domain reports the concept or question, and for a circle its whole path.
- **What the start checks, and what only a test checks.** The start refuses what would break the agent: no concept, a repeated or malformed ID, an unknown prerequisite, a circle, a missing or blank text, a question without key points, a concept without questions. That a note has 100 to 300 words, and a concept two or three questions, is a matter of quality: a test on the real file checks it, and the tests' made-up course may be smaller.
- **Endpoints without a learner:** `GET /v1/concepts` and `GET /v1/concepts/{id}`, as the spec allows for the course. The response records have no field for a key point, a hint or a question's text, so none can slip out through a mapper.
- **Unknown concept:** 404 with a code of the agent's own, `AGL-COA-0200`. The shared 0005 means a run that found nothing, and 0003 a malformed request.
- **Schema `coach` from the first start**, made by Flyway although it holds no table of ours yet, so that the first issue with a table (#269) adds only its migration.

## Risks

- The course is the agent's own claim about the subject. The notes stay with what is generally accepted and name no product's numbers, which would age.
