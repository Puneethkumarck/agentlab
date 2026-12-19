# Design

## Decisions

### D1. One helper module
`pull.py` holds the `gh` call and the file list, since both scripts had their own copy of each with the same defects.

### D2. The files endpoint, all pages
`gh pr view --json files` stops at 100 files. `gh api --paginate --slurp repos/{owner}/{repo}/pulls/<n>/files` returns every page, and `gh` fills in the repository of the current folder, as `gh pr view` does. GitHub caps the endpoint at 3,000 files.

### D3. Replace, do not guess
A byte that is not UTF-8 becomes U+FFFD. Guessing an encoding per file would be wrong silently.
