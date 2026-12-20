## Decisions

1. **Cut where `Answer` is built** (`AnswerRun.answered`), so the reply, the trace and the eval see the same text. The text is cut in the original string, so list markers and code names stay. `Sentences` finds the place with the rules it counts sentences with, so the eval counts the same.
2. **Move, not refuse.** A refusal costs a step, and #208 showed that a step can cost the answer. The prompt already tells the model to put what is left over into the details.
3. **The eval check on the plain part can no longer fail for too many sentences.** It stays as it is. Cases `1` and `deep-1` pass by construction, and the README says so.
4. **What counts as a reason is in the prompt**: the problem or the decision that led to a thing. A comment beside a setting may hold one, so it is not ruled out.
5. **No recorded reason is an answer, not a "not found"**: the value is known, and that no reason is recorded is the answer to "why".
6. **Look-ups are bounded**: README and decision records, then one search in issues and one in pull requests. Most "why" questions should not need more steps than before; case `7` shows it.

## Eval cases

- `why-1`, the token budget of 200,000 in the frozen copy: the spec #131 gives the tool descriptions sent on every step as the reason, the README the results sent again. Either passes; the bare setting does not.
- `why-2`, the 120 seconds of a research run: searched in the copy's files, issues and pull requests, no reason for that number is there.
- The question about 16 steps is asked live, since the copy still has 10.
