## Context

The library's store returns the steps of a run, each with the whole conversation so far. The spec (#309) wants a Gradle task beside the eval.

## Goals / Non-Goals

**Goals:** see what a run did, for free.

**Non-Goals:** showing runs over HTTP, a user interface, and branching (#315).

## Decisions

**No Spring context.** The command opens a connection to Postgres with the agent's `DATABASE_*` settings and nothing else. So it cannot call a model, and it deletes no old runs by starting.

**The question gets columns of its own,** with the acts. The steps hold it only inside a prompt, and #315 needs it as it was asked. The hash stays: rows saved before have nothing else to be compared by.

**A step shows what it added.** Each saved state holds all messages so far, so the command prints those that the step before did not have.

**The code and its main class are in `testFixtures`,** so that a test can also start it as a program. The Gradle task uses the class path of the `eval` source set, as the reports do. Tests can call it, and it is not part of the agent. Reading the state needs the engine's own serializer, so that part lives in the engine's package.

**Control characters are left out,** because questions come from other people and the output goes to a terminal.

**A file is never overwritten.** A shown run is something one keeps.

## Risks / Trade-offs

- A state saved by another version of the library may not be readable → the command says so and shows the rest. The library reads all steps of a run at once, so one unreadable step hides the others.
- The model's reasoning is not shown, though it is saved → its text is often empty or withheld by the provider.
