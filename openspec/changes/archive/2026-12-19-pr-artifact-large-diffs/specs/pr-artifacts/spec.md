## ADDED Requirements

### Requirement: Every changed file is counted
The Assessment, its chart and the Code Tour SHALL count and list every changed file of the pull request, also when there are more than 100, up to the 3,000 files GitHub lists for a pull request.

#### Scenario: More than 100 files
- **WHEN** the artifacts of a pull request with 116 changed files are made
- **THEN** the Assessment's Size line and the Code Tour both say 116 files, and the lines of all 116 are counted

### Requirement: A diff in any encoding renders
The Code Tour SHALL render a diff that holds bytes that are not valid UTF-8, with those bytes replaced.

#### Scenario: Windows-1252 file
- **WHEN** a changed line holds the Windows-1252 byte `0x92`
- **THEN** the Code Tour shows that line with the replacement character in its place
