# Tasks

## 1. The graph in the domain and the database

- [x] 1.1 `LawStructure` and its jOOQ adapter: references out and in with their order, divisions, definitions; integration tests first
- [x] 1.2 `GraphLookup`: what the model is shown, the limit to acts, the bounds and what counts as given; unit tests first

## 2. Tools and variants

- [x] 2.1 `follow_references` and `look_up_term` with results, notes and tool errors; business tests first
- [x] 2.2 `regulation.variant` with tools and prompt version for each; prompt v2; business tests for both variants

## 3. The eval

- [ ] 3.1 `--variant`, path rules of `graph`, grading by the saved run's variant, the count of questions that used the graph
- [ ] 3.2 README, glossary, threat model, harness

## 4. After the review

- [ ] 4.1 `graph`: the injected question and three deciding ones, read by hand, then the rest
- [ ] 4.2 `search` again under the same settings; results, use of the graph and known failures in the README; each run and its cost on the issue
