# Tasks

## 1. Domain

- [ ] 1.1 `Label`, `LabelSheet` with its rows and `problems`; unit tests for each problem, letter case and tracking parameters
- [ ] 1.2 `LabelComparison`: the three shares and the differing items; unit tests, with no shared `y` too

## 2. The file

- [ ] 2.1 The CSV adapter behind the `LabelSheets` port: awkward titles, semicolons, byte order mark, blank rows, missing columns, the second name; tests on a temporary folder

## 3. The task

- [ ] 3.1 `LabelSheetHandler`: refusals by day state, never overwriting labels, the second sheet; unit tests
- [ ] 3.2 `LabelCommand`, `LabelTool` and the Gradle task; an integration test writes, fills, checks and compares the sheets of a fixture day on a temporary corpus; README and `CONTEXT.md`
