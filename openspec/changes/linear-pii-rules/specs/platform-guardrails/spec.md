## ADDED Requirements

### Requirement: Time of the personal-data rules
The rules that find and mask personal data SHALL take time in proportion to the length of the text, and SHALL NOT fail on any text because of its length. The email rule SHALL read at most 127 labels of a domain, the most DNS allows.

#### Scenario: Long text without spaces
- **WHEN** a text of 60,000 characters without spaces and without personal data is checked and masked
- **THEN** both end within a second, and the text is unchanged

#### Scenario: Addresses that touch
- **WHEN** a text holds `a@b.com_c@d.org`
- **THEN** both addresses are masked

#### Scenario: Longest domain
- **WHEN** a text holds an address whose domain has 127 labels
- **THEN** the whole address is masked

#### Scenario: Domain longer than DNS allows
- **WHEN** a domain has more than 127 labels
- **THEN** the labels after the 127th are not read, so they stay unmasked, and the address is found only when a top-level domain stands among the first 127
