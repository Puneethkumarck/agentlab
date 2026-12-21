# What the drawings are made of

| Element | Means | Drawn as |
| --- | --- | --- |
| Person | Someone who uses or changes the platform | Grey, rounded |
| External system | Something outside this repository | Grey, dashed border |
| Module | A Gradle module | Blue |
| Package | A Java package inside a module | Green-blue |
| Planned | Decided in an ADR, not on `main` | White, dashed border |
| Lane | The part that performs a step | A frame around steps |
| Step | Something one part does during a run | Rectangle |
| Decision | A point where the run can go two ways | Diamond |
| Pipeline | A set of checks that a trigger starts | Yellow |

| Relationship | Means |
| --- | --- |
| Labelled solid arrow in a structure view | Data moves this way |
| Dotted arrow in a structure view | Planned flow |
| Solid arrow in a run view | What happens next |
| Labelled solid arrow in the module view | Depends on, in production code |
| Dotted arrow in the module view | Depends on, in tests and evals only |

A name means the same thing in every view.
