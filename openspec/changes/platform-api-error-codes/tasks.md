## 1. Platform

- [x] 1.1 Test first: `ApiErrorCodesTest` (shared codes, every `RunOutcome`, own-code range, prefix check)
- [x] 1.2 `ApiErrorCodes` in `platform.run`

## 2. Research

- [x] 2.1 `application.config.ErrorPrefix`; `ErrorCodes` from the catalog; `ResearchToolErrors` uses the prefix
- [x] 2.2 `ResearchMapper` takes stop outcomes' codes from the catalog; `ErrorCodesTest` keeps its eleven-code case, its range cases move to the platform
- [x] 2.3 `ToolErrorsDocumentedTest` also checks the API codes against `ERRORS.md`
- [x] 2.4 Run research's controller and business tests that assert codes, and `make fast`
