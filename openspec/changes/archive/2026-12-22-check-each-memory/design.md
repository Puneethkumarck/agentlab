# Design

## Decisions

- **The check comes last,** after the rules in code, so it is paid for only when something is left to store (AG-G3). It gets all accepted proposals of the turn in one call.
- **It sees only numbered quotes and statements,** fenced. Not the kind, the material, the session or the reply: text hidden there cannot argue for itself.
- **Four verdicts:** supported, not supported, about knowledge, about the subject. A reply must give exactly one verdict for each number; a wrong reply is repaired once, like every stage.
- **It fails closed.** A failure of both models, a used-up budget or an invalid reply refuses every proposal with `NOT_CHECKED`. The reply is there already, so the turn ends as answered.
- **Two proposals of one turn are compared after the check.** Otherwise the second one is refused because of a first one that is then not stored.
- **A stop at the limit is audited,** although the turn is answered: the limit did keep a model call from happening (AG-G9).
- **It is a child run,** like the summary, with low effort: a short question with four answers. Both now share one class that starts the child run, traces it and turns a failure into "none".
- **The same model as the coach,** with the same fallback. The check is not independent of the model's mistakes; it is independent of the text that tried to cause them.

## Risks

- The check is a model and can be wrong. #278 measures it with the attack scenarios.
- A run that used its last model call for the reply has none left for the check, so it remembers nothing.
