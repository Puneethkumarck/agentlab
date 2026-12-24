## ADDED Requirements

### Requirement: A free report sets repeated runs before and after a change side by side
One command SHALL write a report from saved runs, without a key, Docker or a model call. It takes the runs from before a change and those from after it. Every question SHALL have the same number of results, and it passes when it passed in more than half of them. The report SHALL name the earlier runs, the acts held before and after, the cost of each later run and their total. For each set it SHALL give the questions passed before and after. It SHALL list, with the reasons, every question that did not pass each time.

#### Scenario: Question that passes less often
- **WHEN** a question passed in all three runs before and in one of three after
- **THEN** the report lists it with 3/3, 1/3 and why it failed

#### Scenario: Question that was not asked before
- **WHEN** a question has results only in the later runs
- **THEN** the report shows it in a table of its own, with its kind, whether it decides, how often it passed, the acts it cited, its cost and its tokens

#### Scenario: Runs that do not belong together
- **WHEN** the later runs differ in model, variant, settings or acts, the earlier ones differ among themselves, the questions have different numbers of results, a question ended in an error, or the later runs lack a question of the earlier ones
- **THEN** no report is written, and the message names the run or the questions

### Requirement: Questions that name no jurisdiction are shown on their own
The report SHALL show every question that holds no name of a country, union, authority or act in a table of its own, and mark those that hold a legal term of one jurisdiction only. For each it SHALL give the acts cited in each run, and its highest number of tokens before and after beside the limit of a run.

#### Scenario: Answered for two jurisdictions
- **WHEN** such a question cites MiCA in one run, and MiCA and Japan's act in another
- **THEN** the table shows the acts of each run

### Requirement: The answers are measured with Japan's act held
The default variant SHALL be asked all 61 questions in three passes with Japan's act held, the questions that name no jurisdiction first, for at most $15 in all. All questions SHALL be asked once before any is asked again. A run that could pass that sum SHALL not be started. The committed report and the README SHALL give the result, and name what became worse.

#### Scenario: Reader asks how Japan is answered
- **WHEN** someone reads the README's evals chapter
- **THEN** it says how many of the twelve questions on Japan pass, how the 49 earlier ones do, and what it cost
