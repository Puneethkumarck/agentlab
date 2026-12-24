## ADDED Requirements

### Requirement: The page works without a mouse, on a small screen and without motion
A person SHALL be able to reach and use everything with the keyboard, in the order in which it stands on the page, with the focus always visible. At 320 pixels wide and at 400 % zoom nothing SHALL scroll sideways or be cut off. With reduced motion set nothing SHALL move. Each view SHALL be a landmark with a heading, and an answer or an ending SHALL have a heading below that of its view.

#### Scenario: Keyboard alone
- **WHEN** a person goes through the page with the Tab key, asks a question and searches
- **THEN** the focus moves through the question, the answer, the search and the acts in this order, and has a visible outline inside the window at every stop, also at 400 % zoom, where only the lower edge of a tall text box may stay below the window

#### Scenario: Longest provision on a small screen
- **WHEN** a search at 320 by 256 pixels finds the longest provision that a search of the real acts can find
- **THEN** all of it can be read by scrolling down only

#### Scenario: Word wider than the screen
- **WHEN** a question, a reply or an act holds a word wider than the screen
- **THEN** the word is broken, and nothing is cut off

#### Scenario: Reduced motion
- **WHEN** the system asks for reduced motion
- **THEN** an animation or a transition on the page does not run

#### Scenario: Jumping between views
- **WHEN** a screen reader lists the landmarks and headings
- **THEN** it finds the banner, the main part, the three views and the answer, and no level is left out
