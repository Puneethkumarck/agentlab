# Design

## Decisions

- **Bayesian knowledge tracing with the spec's values:** start 0.2, learned per review 0.15, slip 0.1, guess 0.1, mastered from 0.95. Good is right; hard and again are wrong. It is computed on every read from the reviews of the concept's questions in the order of their time, like the due times. A changed value needs no migration.
- **Ready is the glossary's word:** not mastered yet, while everything the concept needs first is. Two good answers master a concept, so a learner who answers its first two questions well moves on the same day. One wrong answer costs days, since the next questions of the concept come when they are due.
- **Fewest open prerequisites first** counts indirect ones. The direct ones of a ready concept are mastered, but one further back can fall below 0.95 again after forgotten questions. Ties keep the order of the course.
- **A new question of a mastered concept is not asked,** because it is not ready. After three good reviews, one wrong answer no longer brings a concept below 0.95, so in practice such a question stays unasked. The forgotten question itself still comes back soon: FSRS-7 decides that, not the mastery.
- **A question that was ready once can be answered.** A prerequisite can be forgotten between the asking and the answer, and an answer must not be lost for that. An asking that is open stays valid until it has its answer or the learner is deleted.
- **The tool is `show_progress`, without arguments.** The learner comes from the run (AG-T4). It gives whole percentages, rounded down, so that 94.9% does not read as mastered.
- **Claims change nothing.** What a learner says reaches no code that computes mastery: its only input is the reviews.

## API

`GET /v1/learners/{learner}/progress`: `dueQuestions`, and `concepts` in the order of the course, each with `id`, `title`, `mastery`, `state` (`MASTERED`, `READY`, `WAITING`), `waitsFor` and `dueQuestions`.

## Risks

- The values are the book's, not fitted to anybody. A learner sees a number that looks more exact than it is; the README says so.
