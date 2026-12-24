## ADDED Requirements

### Requirement: Searching one jurisdiction at a time is measured
The default variant SHALL be asked the 23 questions that name no jurisdiction three times for each wording of the prompt that is measured, for at most $10 in all, the two that use the most tokens and `giveaway-wallet` first. With the final wording it SHALL also be asked five questions that name a jurisdiction, compare two, or ask about one that is not held. A run that could pass that sum SHALL not be started. The committed report and the README SHALL together give what passes, the acts cited and the tokens before and after, how many of the three answers to `giveaway-wallet` give the rule of the EU and of Japan, and that the other questions were not asked again. They SHALL say so when it is no better.

#### Scenario: Reader asks whether an answer can leave out a jurisdiction
- **WHEN** someone reads the README's evals chapter
- **THEN** it says how often that was seen before and after, and that no grader checks it

## MODIFIED Requirements

### Requirement: Questions that name no jurisdiction are shown on their own
The report SHALL show every question that holds no name of a country, union, authority or act in a table of its own, and mark those that hold a legal term of one jurisdiction only. For each it SHALL give the acts cited in each run before and after, and its highest number of tokens before and after beside the limit of a run.

#### Scenario: Answered for two jurisdictions
- **WHEN** such a question cites MiCA in one run, and MiCA and Japan's act in another
- **THEN** the table shows the acts of each run
