## 1. Errors as JSON

- [x] 1.1 Integration tests: a request that accepts only XML, the wrong method and path with an `Accept` that excludes JSON, and the JSON content type of every error (a wrong content type with such an `Accept` is a 406, since Spring checks `Accept` first)
- [x] 1.2 `DigestController` produces JSON; `DigestExceptionHandler` sets the content type
- [x] 1.3 `ERRORS.md`
