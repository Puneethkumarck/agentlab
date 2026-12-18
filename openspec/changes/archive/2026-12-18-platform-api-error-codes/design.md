## Context

#49 gave `platform-core` `ToolErrorCodes(prefix)` for tool errors (101–199). The API codes are the other half of the `AGL-<PREFIX>-NNNN` space. `RunOutcome` already lives in `platform.run`, which ArchUnit keeps Spring-free.

## Decisions

- **`ApiErrorCodes` is a record in `platform.run`, built from the prefix,** with the same check as `ToolErrorCodes` (capital letters). It is plain Java, so research's application layer and mapper use it without Spring.
- **`of(RunOutcome)` returns `Optional<String>` through an exhaustive switch:** `ANSWERED` gives none, every other outcome its code. A new `RunOutcome` value fails compilation of the switch, and the unit test iterates `RunOutcome.values()` so the rule is also stated as a test.
- **`code(n)` accepts 200–9999,** so an agent's own codes take neither a shared number nor a tool error code (101–199, same prefix). The issue said "after 001–099"; 100–199 would collide with `ToolErrorCodes`, found while writing the glossary. The four request and model codes and the seven outcome codes are fixed at 1–11, research's numbers today.
- **One prefix constant per agent.** Research's `ErrorPrefix.RESEARCH = "RES"` sits in `domain.research`: the architecture standard lets both the application layer (API codes) and the infrastructure layer (tool codes) depend on the domain, and allows infrastructure into `application.config` only for properties records (code review).
- **Research keeps all eleven constants in `ErrorCodes`, each built from the catalog**, as the coding standard asks for one constants class; the mapper is unchanged.
- **The mapper keeps its guard.** `errorCodeOf` still rejects `ANSWERED`, `NOT_FOUND` and `INVALID_ANSWER` as "Not a stop outcome", because those have their own response mappings; the stop outcomes take their code from the catalog.

## Risks / Trade-offs

- `ApiErrorCodes` and `ToolErrorCodes` each check the prefix. Two six-line checks are cheaper than a shared type both packages would depend on, and the messages name which codes failed.
