# Tasks

## 1. Module

- [ ] 1.1 `agents/regulation` in `settings.gradle` with its architecture and test-shape tests first, then the application class, `application.yml` and logging

## 2. Reading an act

- [ ] 2.1 Domain: `Act`, `Provision`, `ProvisionAddress` with its unit tests
- [ ] 2.2 `EuActParser`: unit tests on small snippets for each rule and each refusal, then on MiCA for counts and hand-picked provisions word for word
- [ ] 2.3 The corpus folder: manifest, MiCA's file, `.gitattributes`; `CorpusFolderAdapter` with hash checks; unit tests on a temporary folder

## 3. Storing it

- [ ] 3.1 Flyway migration and `CorpusRepositoryAdapter`; integration tests: stored and read back, left alone, replaced, two at once, a failure halfway
- [ ] 3.2 `CorpusHandler` and its start before readiness; unit tests

## 4. Showing it

- [ ] 4.1 `GET /v1/acts`, the exception handler and `ERRORS.md`; business tests on the made-up act, with Postgres down too

## 5. Running it

- [ ] 5.1 Dockerfile, compose service and its test; the image built and asked once by hand
- [ ] 5.2 `agents/regulation/README.md` with the attribution and the rules that apply; the stack table of the main README
