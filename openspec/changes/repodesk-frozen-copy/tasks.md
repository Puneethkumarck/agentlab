## 1. The stand-in

- [x] 1.1 Find out what the pinned server returns for each tool (read-only)
- [x] 1.2 Bring the shop's data into the served shape on loading; share everything after that; the existing tests pass
- [x] 1.3 Issue and pull request search, code search, run filters, pages and totals by GitHub's rules, with unit tests
- [x] 1.4 Serve changed files, reviews, comments and people from the data instead of constants

## 2. The copy

- [x] 2.1 The scan, with its list of made-up values, test-first
- [x] 2.2 Saving and loading a copy, with `copy.json`
- [x] 2.3 The command: read, check the moment, scan, save; tested against the stand-in itself and a small git repository
- [x] 2.4 `frozenCopy` in Gradle and `make frozen-copy`
- [x] 2.5 The invented issue

## 3. The real copy

- [x] 3.1 Take the copy; compare some searches and reads with GitHub
- [x] 3.2 Tests over the saved copy: every tool and method, the scan, the invented issue
- [x] 3.3 READMEs; a comment on #141 with the cases that moved
