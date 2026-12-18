## 1. Platform

- [x] 1.1 Test first: `ApiErrorCodesTest` (shared codes, every `RunOutcome`, own-code range, prefix check)
- [x] 1.2 `ApiErrorCodes` in `platform.run`

## 2. Research

- [x] 2.1 `application.config.ErrorPrefix`; `ErrorCodes` from the catalog; `ResearchToolErrors` uses the prefix
- [x] 2.2 `ResearchMapper` takes stop outcomes' codes from the catalog; `ErrorCodesTest` keeps its eleven-code case, its range cases move to the platform
- [x] 2.3 `ToolErrorsDocumentedTest` (renamed `ErrorCodesDocumentedTest`) also checks the API codes against `ERRORS.md`
- [x] 2.4 Run research's controller and business tests that assert codes, and `make fast`

## 3. Review fixes

- [x] 3.1 Test first: both catalogs give Latin digits whatever the default locale (`Locale.ROOT`)
- [x] 3.2 `ErrorCodes` keeps all eleven constants from the catalog; the mapper and `ErrorCodesTest` are as on `main` but for the moved range cases
- [x] 3.3 `ErrorPrefix` moves to `domain.research`; reserved-number test includes 150
