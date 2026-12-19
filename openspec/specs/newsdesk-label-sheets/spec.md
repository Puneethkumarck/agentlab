# newsdesk-label-sheets Specification

## Purpose

Lets the owner label every feed item of a complete news day in a spreadsheet, shows whether a filled sheet still matches its day, and measures how steady the labels are.

## Requirements

### Requirement: A sheet lists the frozen day
The label task SHALL write one CSV sheet for a complete news day into the corpus folder's `labels`, with one row per item in the day's order: number, feed, title, teaser, link, and empty cells for in scope and category. The items SHALL come from the news desk's own day builder. The corpus folder SHALL be the `newsdesk.corpus.directory` setting, and nothing SHALL be written outside it. The Gradle task SHALL refuse to run when `NEWSDESK_CORPUS_DIR` is not set.

#### Scenario: Ordinary day
- **WHEN** the owner writes the sheet of 2026-02-10
- **THEN** `labels/2026-02-10.csv` lists the ten items of that day with both label cells empty

### Requirement: Only complete days
The task SHALL refuse a day that is not complete, a partial day included, and SHALL name each feed with a gap and why. No file SHALL be written.

#### Scenario: Partial day
- **WHEN** the owner writes the sheet of 2026-03-10
- **THEN** it is refused naming the gaps of `authority` and `tollgate`

#### Scenario: Day not captured
- **WHEN** the owner writes the sheet of 2026-02-01
- **THEN** it is refused as not captured

### Requirement: Labels are never overwritten
The task SHALL refuse to write over a sheet in which any row has an in-scope mark or a category, or that it cannot read. A sheet without labels SHALL be written again.

#### Scenario: One label
- **WHEN** one row of the existing sheet has an in-scope mark
- **THEN** writing the sheet is refused and the file is unchanged

### Requirement: Sheets survive a spreadsheet
Titles with commas, quotes, line breaks or a leading `=` SHALL stay in their own cell as text. The reader SHALL accept what spreadsheets write: commas, semicolons or tabs, with or without a byte order mark, other columns and wholly blank rows.

#### Scenario: Awkward titles
- **WHEN** a day has titles with a comma, a quote, a line break and a leading `=`
- **THEN** each is one cell of its item's row, and the one starting with `=` is text and not a formula

#### Scenario: Saved with semicolons
- **WHEN** a filled sheet comes back with semicolons, a byte order mark and a blank last row
- **THEN** its labels are read as typed

### Requirement: The check compares a sheet with its day
The check SHALL list every item missing from the sheet, every extra or repeated item, every blank in-scope mark, every mark other than `y` or `n`, and every `y` without a category of `regulation`, `market`, `technology`, `business` or `none`. A category on an `n` SHALL be listed too. Items SHALL be matched by normalised link. Marks and categories SHALL be read in any letter case. The task SHALL exit with an error when the list is not empty.

#### Scenario: Filled sheet
- **WHEN** every item is marked and every `y` has a category
- **THEN** the check passes

#### Scenario: Every kind of problem
- **WHEN** a sheet misses an item, holds one of another day, and has a blank, a `maybe` and a `y` without a category
- **THEN** the check lists all five

#### Scenario: Tracking parameters
- **WHEN** a link in the sheet carries a `utm_` parameter
- **THEN** it still matches its item

### Requirement: A second sheet measures steadiness
The task SHALL write a second blank sheet, under its own name, for a day whose first sheet has labels. It SHALL compare two checked sheets: the share of items with the same in-scope mark, over all items and over those either sheet marks `y`; the share of items both mark `y` that have the same category; and the items that differ. A share over no items SHALL be shown as not applicable.

#### Scenario: Second sheet
- **WHEN** the first sheet of a day has labels and the owner writes the second
- **THEN** `labels/<date>.second.csv` is blank and the first sheet is unchanged

#### Scenario: No first labels
- **WHEN** the first sheet has no labels, or does not exist
- **THEN** the second sheet is refused

#### Scenario: Two passes
- **WHEN** ten items are labelled twice, three marked `y` both times, one only the second time, and one of the three with another category
- **THEN** the comparison shows 9 of 10, 3 of 4 and 2 of 3, and lists the two items that differ

#### Scenario: Unfinished second pass
- **WHEN** the second sheet still has a blank
- **THEN** nothing is compared and its problems are listed
