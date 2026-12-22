# Spec Delta

## ADDED Requirements

### Requirement: The e-money directive is held
The default corpus SHALL hold the consolidated Directive 2009/110/EC of 2018-01-13 (CELEX 02009L0110-20180113) with the key `emd`, as an official file read by the same parser as MiCA. No text of its articles SHALL be lost, and notes after the last article SHALL NOT become part of it.

#### Scenario: Both acts are listed
- **WHEN** a caller lists the acts in the default folder
- **THEN** MiCA and the E-Money Directive are both there, each with its version date and origin

#### Scenario: Definition numbered with a full stop
- **WHEN** the directive is read
- **THEN** `emd:2(2)` holds the definition of "electronic money"

#### Scenario: Last article
- **WHEN** the directive is read
- **THEN** `emd:24` is "This Directive is addressed to the Member States." and nothing else
