## Context

`AnswerValidator` returns a list of problems, and the platform gives an answer with problems one repair. The style numbers of the evals already split text into sentences (`Sentences`, in the test fixtures).

## Decisions

- **`Sentences` moves from the evals to `domain.answer`.** The agent and the evals then agree on what a sentence is. The estimate of the passive voice stays in the evals.
- **When in doubt, it splits.** A missed end makes a good sentence look too long and uses up the only repair; one split too many costs nothing. So a sentence also ends at a full stop before a closing quote or bracket.
- **Each long sentence is one problem**, named by its first words, as the model wrote them, and its length, so that one repair can fix all of them.
- **Lists belong in the details.** The issue's text asks for a list wherever there are three or more items. The plain part has at most three sentences, and each list item is one, so prompt v6 names the details. What a not-found answer says is missing is a few words.
- **The missing part of a not-found answer is not checked for long sentences.** It has its own limit of 200 characters, and it often needs the one repair for that already. The prompt's rules hold for it.
- **The 20 words for an instruction stand in the prompt only.** Code cannot tell an instruction from another sentence.
- **An answer whose repair still has a long sentence is refused**, as with any other problem. How often that happens shows in the eval that comes with #170.

## Risks

- [A long sentence costs a second model call] → the prompt asks to look for long sentences before `final_answer`. The recordings show whether the first answer holds, since a recorded answer may have no repair.
