# Design

## Context

`NewsDayProvider` already gives a frozen day and its state. Nothing here contradicts ADR-0001 (news desk): sheets hold publishers' text, so they are written only inside the corpus folder.

## Decisions

### D1. CSV in `labels/<date>.csv` and `labels/<date>.second.csv`
Columns: `number, feed, title, teaser, link, in scope, category`. UTF-8 with a byte order mark, without which Excel garbles accents. A plain file diffs in git and opens everywhere; XLSX would need Apache POI and does neither.

### D2. Reading is lenient about what spreadsheets change
Excel saves `;` in many European locales and Numbers may add or drop the mark, so the reader takes the delimiter that occurs most in the header row (`,`, `;` or tab), finds columns by name in any letter case, ignores columns it does not know and rows that are wholly blank, and replaces bytes that are not UTF-8. Only link, in scope and category are read: a spreadsheet may reformat a title that looks like a date, and no label depends on it.

### D3. A cell that starts a formula gets a leading apostrophe
Titles and teasers starting with `=`, `+`, `-` or `@` are written with `'` in front, so no spreadsheet evaluates publishers' text. Nothing reads these cells back, so nothing has to remove it.

### D4. Raw rows, checked by the domain
`LabelSheet` holds rows as typed: link, in scope, category. `LabelSheet.problems(NewsDay)` lists every difference at once, so the owner fixes a sheet in one go. Links are normalised with `ItemLink` before they are compared. `labels()` turns a clean sheet into `Map<ItemLink, Label>` for the comparison and, later, the eval (#96). A category on an `n` row is a problem, since it is most likely a slip in the mark.

### D5. `second` needs a labelled first sheet
The second pass exists to measure how steady the first one is. The handler's `compare` first checks both sheets and refuses to score one with problems.

### D6. One main class, one task
`LabelTool` boots the application without a web server, runs `LabelCommand` and exits 1 when the command was refused or found a problem. A `JavaExec` gives it the owner's `NEWSDESK_CORPUS_DIR`. It is not an application runner, so the deployed service never sees it. No model is called.

### D7. `Category` moves in early
#93 adds `domain.digest.Category` on a branch that waits for its recordings. The same file is added here, so the two merge without a conflict.

## Risks / Trade-offs

- [With the default corpus folder a sheet would be written into this repository] → the Gradle task refuses to run without `NEWSDESK_CORPUS_DIR`.
- [The terminal shows publishers' titles] → only links and item numbers are printed.
