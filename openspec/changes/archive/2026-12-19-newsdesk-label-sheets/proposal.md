# Proposal

## Why

The owner labels whole news days, and every variant is graded against those labels. The labelled items must be exactly the ones the variants see, and a filled sheet must be shown to still match its day before anyone trusts a score from it (issue #94, spec #86).

## What Changes

- One local task, `:agents:newsdesk:labels`, with three commands: `write` a blank sheet for a complete day, `check` a filled sheet against its day, and `compare` a day's two sheets.
- A sheet is a CSV file in the corpus folder's `labels/`, one row per item of the frozen day, which a spreadsheet can open and save.
- A day that is not complete is refused, naming each gap. A sheet that holds any label is never overwritten.
- A second, blank sheet under its own name lets the owner label a day again without seeing the first pass.

Out of scope: labelling itself (#95, #104) and the eval that reads the labels (#96).

## Capabilities

### New Capabilities
- `newsdesk-label-sheets`: how a day's label sheet is written, checked and compared.

### Modified Capabilities

## Impact

- `agents/newsdesk`: new domain package `label`, a CSV adapter, a command and a main class of its own. Adds `jackson-dataformat-csv`.
- No change to the platform, the API or any model call.
