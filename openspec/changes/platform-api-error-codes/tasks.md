## 1. Platform

- [ ] 1.1 Test first: `ApiErrorCodesTest` (shared codes, every `RunOutcome`, own-code range, prefix check)
- [ ] 1.2 `ApiErrorCodes` in `platform.run`

## 2. Research

- [ ] 2.1 `application.config.ErrorPrefix`; `ErrorCodes` from the catalog; `ResearchToolErrors` uses the prefix
- [ ] 2.2 `ResearchMapper` takes stop outcomes' codes from the catalog; `ErrorCodesTest` keeps its eleven-code case, its range cases move to the platform
- [ ] 2.3 `ToolErrorsDocumentedTest` also checks the API codes against `ERRORS.md`
- [ ] 2.4 Run research's controller and business tests that assert codes, and `make fast`
