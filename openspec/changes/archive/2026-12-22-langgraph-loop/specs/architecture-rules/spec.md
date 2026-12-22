## ADDED Requirements

### Requirement: No LangGraph4j in domain or application
The shared rules SHALL forbid classes in `<base>.domain` and `<base>.application` from depending on LangGraph4j (`org.bsc.langgraph4j`).

#### Scenario: Domain uses a graph
- **WHEN** a domain class depends on `org.bsc.langgraph4j.StateGraph`
- **THEN** the rule fails and names the class

#### Scenario: Infrastructure uses a graph
- **WHEN** an infrastructure class depends on LangGraph4j
- **THEN** the rule passes
