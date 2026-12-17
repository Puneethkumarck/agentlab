## 1. Assessment on open pull requests

- [x] 1.1 Test first: a fake `gh` for an open and a merged pull request; the open case fails with today's script. Run with `python3 -m unittest discover -s .claude/skills/pr-artifact`
- [x] 1.2 State line says `open` when `mergedAt` is null, merged wording unchanged; the test passes
- [x] 1.3 `make fast` passes
