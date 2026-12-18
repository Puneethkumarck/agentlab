## 1. Check

- [x] 1.1 Replace `noSecretsInWorkflows` with `noHardcodedKeysInWorkflows` in the root `fast` task
- [x] 1.2 Show it passing on named secret references and an empty value, and failing on a provider key in a step's env and in a `run` command, on a quoted or bare literal for a `*_KEY` or `*_TOKEN`, on `secrets: inherit` and on `toJSON(secrets)`; the current workflows pass
