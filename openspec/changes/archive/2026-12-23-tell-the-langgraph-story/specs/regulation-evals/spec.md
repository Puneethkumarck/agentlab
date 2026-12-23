## MODIFIED Requirements

### Requirement: The README explains the agent and its results
The README SHALL explain the agent with pictures, as those of the other agents do, and SHALL state the threshold, the pass rate, the cost per run and the known failures. It SHALL explain the `langgraph` variant to a reader who has never used LangGraph: what it is, how its graph of steps differs from the graph of the law, how a run is saved, resumed and branched, how to try it, and what the framework gave and took. The main README, its road picture and the stack table SHALL show agent 4 as built.

#### Scenario: Reader wants the result
- **WHEN** a reader opens the README
- **THEN** it gives each variant's result over three runs, with the acts held, and leads to the report

#### Scenario: Reader new to LangGraph
- **WHEN** a reader who knows neither graph opens the chapter on `langgraph`
- **THEN** it says which graph holds steps and which holds the law, with a drawing of each
