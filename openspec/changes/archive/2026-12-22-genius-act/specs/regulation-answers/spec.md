# Spec Delta

## ADDED Requirements

### Requirement: A pinpoint reads as its law does
Code SHALL write each pinpoint in the form of the act's format: "MiCA Art. 36(1)(a)" for a consolidated EU act and "GENIUS Act § 4(a)(1)" for a US public law. Search results, tool results and citations SHALL use the same form.

#### Scenario: Answer citing both laws
- **WHEN** an answer cites `mica:50(1)` and `genius:4(a)(11)`
- **THEN** the pinpoints are "MiCA Art. 50(1)" and "GENIUS Act § 4(a)(11)"
