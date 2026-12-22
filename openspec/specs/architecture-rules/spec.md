# architecture-rules Specification

## Purpose

Holds every agent module, and the platform's Spring-free `run` package, to one set of architecture rules, defined once in `platform-test` and run in the fast gate.

## Requirements

### Requirement: Hexagonal layers
For an agent's base package, the shared rules SHALL allow only these dependencies between layers: domain on no other layer; application (all of `<base>.application` but `application.config`) and infrastructure on the domain, the contracts and `application.config`, never on each other; `application.config` never on infrastructure.

#### Scenario: Domain depends on infrastructure
- **WHEN** a class in `<base>.domain` depends on a class in `<base>.infrastructure`
- **THEN** the layer rule fails and names both classes

#### Scenario: Application depends on infrastructure
- **WHEN** a class in `<base>.application.controller` depends on a class in `<base>.infrastructure`
- **THEN** the layer rule fails

#### Scenario: Any application class depends on infrastructure
- **WHEN** a class in `<base>.application.service` depends on a class in `<base>.infrastructure`
- **THEN** the layer rule fails

#### Scenario: Configuration depends on infrastructure
- **WHEN** a class in `<base>.application.config` depends on a class in `<base>.infrastructure`
- **THEN** the layer rule fails

#### Scenario: Compliant layers
- **WHEN** infrastructure and application classes depend only on the domain
- **THEN** the layer rule passes

### Requirement: Framework-free domain
The shared rules SHALL forbid domain classes from depending on persistence, web, messaging, HTTP-client or JSON types, and on any Spring type outside `org.springframework.stereotype` and `org.springframework.transaction.annotation`, the Spring exceptions the Architecture Standards' layer table allows.

#### Scenario: Domain uses a JSON type
- **WHEN** a domain class depends on a `tools.jackson` type
- **THEN** the framework-free rule fails

#### Scenario: Domain uses Spring web
- **WHEN** a domain class depends on a type in `org.springframework.web`
- **THEN** a domain rule fails

#### Scenario: Domain uses the allowed Spring exceptions
- **WHEN** a domain class is annotated `@Service` or `@Component`, has a `@Transactional` method and a `jakarta.validation` constraint
- **THEN** the domain rules pass

#### Scenario: Domain uses a transaction manager
- **WHEN** a domain class depends on `org.springframework.transaction.PlatformTransactionManager`
- **THEN** the Spring rule fails

### Requirement: Building blocks in their layers
The shared rules SHALL require JPA entities to live in `<base>.infrastructure.db`, REST controllers in `<base>.application.controller`, and every infrastructure class named `*Adapter` to implement a domain port.

#### Scenario: Controller outside the controller package
- **WHEN** a class annotated `@RestController` lives in `<base>.infrastructure`
- **THEN** the controller rule fails

#### Scenario: Adapter implementing no port
- **WHEN** an infrastructure class named `WeatherAdapter` implements no interface from `<base>.domain`
- **THEN** the adapter rule fails

### Requirement: General coding rules
The shared rules SHALL forbid standard streams, `java.util.logging`, field injection and throwing generic exceptions in production classes under the base package.

#### Scenario: Production class prints to standard out
- **WHEN** a production class calls `System.out.println`
- **THEN** the general coding rule fails

#### Scenario: Class outside the base package
- **WHEN** the general coding rules for one base package are checked against classes outside it
- **THEN** those classes are not checked

### Requirement: Tests in the package of their class
The shared rules SHALL require each test class to reside in the package of the class it tests.

#### Scenario: Test in another package
- **WHEN** `ThingTest` lives in a different package from `Thing`
- **THEN** the test-package rule fails

### Requirement: No Spring AI or provider SDK in domain or application
The shared rules SHALL forbid classes in `<base>.domain` and `<base>.application` from depending on `org.springframework.ai` or a provider SDK (`com.anthropic`, `com.openai`).

#### Scenario: Domain imports ChatClient
- **WHEN** a domain class depends on `org.springframework.ai.chat.client.ChatClient`
- **THEN** the rule fails and names the class

#### Scenario: Application uses the Anthropic SDK
- **WHEN** a class in `<base>.application.config` depends on a type in `com.anthropic`
- **THEN** the rule fails

#### Scenario: Infrastructure uses Spring AI
- **WHEN** an infrastructure class depends on `ChatClient`
- **THEN** the rule passes

### Requirement: Domain uses only the platform's run package
The shared rules SHALL allow domain classes to depend on `com.agentlab.platform.run` and SHALL forbid them from depending on any other `com.agentlab.platform` package.

#### Scenario: Domain uses the run budget
- **WHEN** a domain class depends on a type in `com.agentlab.platform.run`
- **THEN** the platform rule passes

#### Scenario: Domain uses a platform advisor
- **WHEN** a domain class depends on a type in another `com.agentlab.platform` package
- **THEN** the platform rule fails

### Requirement: Spring-free run package
A shared rule SHALL forbid classes in `com.agentlab.platform.run` from depending on any `org.springframework` type, Spring AI included, and `platform-core`'s unit tests SHALL check it against `platform-core`'s classes.

#### Scenario: Run package imports Spring AI
- **WHEN** a class in `com.agentlab.platform.run` depends on a Spring AI type
- **THEN** the run-package rule fails

#### Scenario: Run package imports Spring
- **WHEN** a class in `com.agentlab.platform.run` depends on a type in `org.springframework.stereotype`
- **THEN** the run-package rule fails

#### Scenario: platform-core fast gate
- **WHEN** `make fast` runs
- **THEN** the run-package rule is checked against `platform-core`'s production classes

### Requirement: Agent modules run the shared rules in the fast gate
Each agent module SHALL run every shared agent rule against its own production classes in its unit tests, and a module with no production classes yet SHALL pass.

#### Scenario: Research module
- **WHEN** `make fast` runs
- **THEN** the research module's `ArchitectureTest` checks every shared agent rule against `com.agentlab.research`

#### Scenario: Module with no production code
- **WHEN** a module has no production classes
- **THEN** every shared rule passes rather than failing as empty

### Requirement: Rules shown to fail on a violation
`platform-test`'s own tests SHALL check each shared rule against a violating fixture class and assert that it fails, and against a compliant fixture and assert that it passes.

#### Scenario: Violating fixture
- **WHEN** the rule tests run in `make fast`
- **THEN** each rule fails on its violating fixture and the test asserts that failure

### Requirement: Tools built through AgentTools
No class of an agent module SHALL depend on Spring AI's `ToolCallbacks` or `MethodToolCallbackProvider`, by call or method reference. No class SHALL pass objects to `ChatClient`'s `tools(Object...)` or `defaultTools(Object...)`, since Spring AI expands `@Tool` objects there in reflection order, and no class SHALL call an overload of its `toolCallbacks(...)` or `defaultToolCallbacks(...)`, which Spring AI removes in 3.0.0. Agents SHALL build their tools with `AgentTools.from` and pass them to a `ChatClient` request with `AgentTools.passTo`, which takes `ToolCallback`s only and keeps their order. The rule SHALL be part of `agentRules`.

#### Scenario: Agent builds tools from Spring AI directly
- **WHEN** a class in an agent module calls `ToolCallbacks.from` or `MethodToolCallbackProvider.builder()`, or references `ToolCallbacks::from`
- **THEN** `toolsBuiltThroughAgentTools` fails naming that class

#### Scenario: Agent hands a tool object to ChatClient
- **WHEN** a class calls `tools(...)` on a `ChatClient` request or `defaultTools(...)` on a `ChatClient` builder
- **THEN** `toolsBuiltThroughAgentTools` fails naming that class

#### Scenario: Agent uses a deprecated ChatClient method
- **WHEN** a class calls any overload of `toolCallbacks(...)` on a `ChatClient` request or of `defaultToolCallbacks(...)` on a `ChatClient` builder
- **THEN** `toolsBuiltThroughAgentTools` fails naming that class and `AgentTools.passTo`

#### Scenario: Agent builds tools through AgentTools
- **WHEN** an agent's classes build their tools only with `AgentTools.from` and pass them with `AgentTools.passTo`
- **THEN** the rule passes

#### Scenario: Tools keep their order
- **WHEN** callbacks sorted by name are passed with `AgentTools.passTo`
- **THEN** the model receives their definitions in that order

### Requirement: Every shared agent rule runs in each agent module
`AgentArchitectureTest` SHALL check every rule `agentRules` returns, as one dynamic test per rule, so a rule added to `agentRules` runs in every agent module's fast gate without a hand-written test.

#### Scenario: A rule is added to agentRules
- **WHEN** a rule is added to `agentRules`
- **THEN** each agent module's `ArchitectureTest` runs it, under the rule's description

### Requirement: No FunctionToolCallback in an agent
No class of an agent module SHALL depend on Spring AI's `FunctionToolCallback`, since it converts a tool's arguments outside its error handling and a malformed call then fails the run. The rule's message SHALL name the alternatives: a `@Tool` method built with `AgentTools.from`, or the platform's `FinalAnswerCallback`. The rule SHALL be part of `agentRules`.

#### Scenario: Agent builds a function tool
- **WHEN** a class in an agent module calls `FunctionToolCallback.builder`
- **THEN** `toolsAreNotFunctionCallbacks` fails naming that class and the alternatives

#### Scenario: Agent uses @Tool methods
- **WHEN** an agent's tools are `@Tool` methods built with `AgentTools.from`
- **THEN** the rule passes

### Requirement: No LangGraph4j in domain or application
The shared rules SHALL forbid classes in `<base>.domain` and `<base>.application` from depending on LangGraph4j (`org.bsc.langgraph4j`).

#### Scenario: Domain uses a graph
- **WHEN** a domain class depends on `org.bsc.langgraph4j.StateGraph`
- **THEN** the rule fails and names the class

#### Scenario: Infrastructure uses a graph
- **WHEN** an infrastructure class depends on LangGraph4j
- **THEN** the rule passes
