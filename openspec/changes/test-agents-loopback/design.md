## Context

Agents are started in tests by `@SpringBootTest` base classes in each module, by fixtures that use `SpringApplicationBuilder`, and by the eval and recording programs. All of them have `platform-test` on the classpath. `platform-core` already sets defaults with an `EnvironmentPostProcessor` named in `META-INF/spring.factories`.

## Goals / Non-Goals

**Goals:** one place for all agents, also the ones not written yet, and also when a test is started from an IDE. A start that listens elsewhere fails.

**Non-Goals:** the address of the built jar. The regulation assistant's page tests start it as a program of its own, without `platform-test`, and `AgentProgram` goes on naming the address itself. 

## Decisions

**A default and a check, both in `platform-test`.** An environment post-processor adds `server.address=127.0.0.1` below every other setting. A listener looks at the final environment just before the context is refreshed, and refuses an address that is missing or not a loopback one. Without the default each module would have to remember the setting; without the check a module's own setting could quietly undo it.

**Not a Gradle setting.** A system property or an environment variable in the root build would miss tests started from an IDE, and the eval programs.

**The stand-in servers too.** Watching the ports of a test run showed that the shared WireMock server, which plays the model, listened on all addresses. A test could reach another program in its place in the same way, so it and the other WireMock servers bind to `127.0.0.1`.

## Risks / Trade-offs

- A test that has to listen on another address cannot. None does; Docker Compose tests run the built image.
