# Tasks

Each group: tests first, in a commit of their own, then the code.

## 1. Provisions in pieces

- [x] 1.1 `ProvisionText`: pieces, parts within a limit, what each part holds; unit tests, and all of MiCA
- [x] 1.2 `CorpusRepository`: a provision with those below it, and the opening words above; integration tests
- [x] 1.3 `ProvisionAddress`: read a model's address without an exception

## 2. What may be cited

- [x] 2.1 `GivenProvisions`: pieces by step, provisions given in full, whether a text named an act
- [x] 2.2 `AnswerValidator`: every problem of the requirement "An invalid answer is repaired once", and outside acts

## 3. Lookups

- [x] 3.1 `ProvisionLookup` and `ModelLookup`: search with whole and shortened results, read by part, the limit to acts
- [x] 3.2 It replaces `SearchHandler`, also for the search endpoint

## 4. The loop

- [x] 4.1 Spring AI's Anthropic starter, settings, `compose.yaml` with `RegulationComposeTest` first; start without a key
- [x] 4.2 Tools, tool errors, final answer with its field order, prompts, run context, adapter
- [x] 4.3 Guards find nothing in the real corpus and the eval questions

## 5. The endpoint

- [x] 5.1 Business tests with a scripted model on made-up acts: answer, repaired and invented citation, same-reply read, long provision, not found with an outside act, refused run, each budget stop, limit to acts, both models down, request on the wire, trace and cost
- [x] 5.2 Controller, mapper, error codes and `ERRORS.md`
- [x] 5.3 README: asking, settings, the rules table
