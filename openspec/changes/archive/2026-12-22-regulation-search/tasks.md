# Tasks

## 1. What is searched

- [x] 1.1 `Provision` keeps its own words outside its points; `SearchTexts` splits an act, unit-tested without the model
- [x] 1.2 The embedding adapter behind `TextEmbedder`; integration tests: prefix, what fits, 384 dimensions

## 2. Storing and ranking

- [x] 2.1 Migration and repository: search text and vector stored with the provisions; the hash covers the model
- [x] 2.2 The search statement; integration tests with vectors set by hand for order, ties, acts and words

## 3. Searching

- [x] 3.1 `SearchHandler`, `POST /v1/searches`, errors and `ERRORS.md`; unit and business tests
- [x] 3.2 An integration test with the real model on MiCA

## 4. Running it

- [x] 4.1 Dockerfile and README; the image built and searched once by hand
