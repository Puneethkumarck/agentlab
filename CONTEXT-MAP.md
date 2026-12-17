# Context Map

## Contexts

- [Platform](./platform-core/CONTEXT.md): the words every agent shares (run, step, budget), used by `platform-core`, `platform-test` and `platform-eval`
- [Research assistant](./agents/research/CONTEXT.md): agent 1, answers one factual question from public sources and cites them

## Relationships

- **Research assistant → Platform**: each question is one run; a research report is what a run that ends with an answer returns
