## Decisions

1. **Cut where `Answer` is built** (`AnswerRun.answered`), so the reply, the trace and the eval see the same text. The text is cut in the original string, so list markers and code names stay. `Sentences` finds the place with the rules it counts sentences with, so the eval counts the same.
2. **Move, not refuse.** A refusal costs a step, and #208 showed that a step can cost the answer. The prompt already tells the model to put what is left over into the details.
3. **The eval check on the plain part can no longer fail for too many sentences.** It stays as it is. Cases `1` and `deep-1` missed only this check with v12, and the README says so.
4. **What counts as a reason is in the prompt**: the problem or the decision that led to a thing. A comment beside a setting may hold one, so it is not ruled out.
5. **No recorded reason is an answer, not a "not found"**: the value is known, and that no reason is recorded is the answer to "why".
6. **Look-ups are bounded**: README and decision records, then one search in issues and one in pull requests. The searches come only when the first two do not give the reason. Case `7`, a "why" question from before, shows the steps and the cost.

7. **Language: the prompt names no list.** The model knows the language of the question better than a detector would. Code only stops assuming English: marks that end a sentence, and words without spaces (two Chinese or Japanese signs, five Thai ones, as rough averages).
8. **"Not found" keeps its English opening unless the model wrote one.** The opening is recognised by the repository's name before a colon. So a reply never lacks it, and no field is added for it.
9. **Fixed replies stay in English.** Code writes them when no model can, so each language would need a translation.
10. **A diagram with letters the font lacks is not drawn.** It would show empty boxes. Adding fonts for Chinese, Japanese and Korean would add about 100 MB to the image; the answer holds everything anyway.

## Eval cases

- `why-1`, why Socket Mode: the reason is in ADR-0001 of the agent. #131 gives the reason for the token budget, but past the part of a long issue that the agent is shown, so that question was dropped.
- `why-2`, the 120 seconds of a research run: searched in the copy's files, issues and pull requests, no reason for that number is there.
- `lang-1` to `lang-4`: German, Japanese, a "not found" in Spanish, and Kannada. Screening gets 17 cases in nine languages. With v3 a Hindi "can anyone look at my PR?" got an answer, so v4 says that such a request is work.
- The question about 16 steps is asked live, since the copy still has 10.
