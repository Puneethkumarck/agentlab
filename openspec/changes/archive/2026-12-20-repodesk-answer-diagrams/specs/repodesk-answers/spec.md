## ADDED Requirements

### Requirement: A flow or connected parts can be shown in a diagram
An answer MAY hold one diagram, which the model gives as names of boxes and arrows between them, never as markup. A diagram SHALL have 2 to 8 boxes, each with a name of its own of at most 30 characters, and 1 to 10 arrows, each between two different boxes that exist, with a label of at most 20 characters or none. Every box SHALL have an arrow, and two boxes SHALL have at most one arrow in each direction. The checks of web addresses and of what notifies people SHALL hold for names and labels too. The prompt SHALL ask for a diagram only when the answer explains a flow or how parts connect, SHALL ask that it rests on what was read, and SHALL ask for an answer that makes sense without it.

#### Scenario: Flow explained
- **WHEN** an answer holds a diagram of three boxes and two arrows
- **THEN** the thread gets the answer and then a PNG of the diagram

#### Scenario: Arrow to nowhere
- **WHEN** an arrow names a box that does not exist, or a limit is broken
- **THEN** the model is told once, and the repaired answer is posted

### Requirement: Code draws the diagram and loads nothing
Code SHALL draw the diagram as a PNG from the checked names and labels, as plain characters, and SHALL load nothing from outside for it. No box SHALL cover another, and arrows SHALL start and end at the edges of their boxes.

#### Scenario: Markup in a name
- **WHEN** the name of a box holds `<img src=x>`
- **THEN** the picture shows these characters

#### Scenario: Arrows in a circle
- **WHEN** two boxes point to each other
- **THEN** both arrows are drawn beside each other
