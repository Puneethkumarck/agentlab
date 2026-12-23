## ADDED Requirements

### Requirement: Time of the personal-data rules
The rules that find and mask personal data SHALL take time in proportion to the length of the text, and SHALL NOT fail on any text because of its length.

#### Scenario: Long text without spaces
- **WHEN** a text of 60,000 characters without spaces and without personal data is checked and masked
- **THEN** both end within a second, and the text is unchanged

#### Scenario: Addresses that touch
- **WHEN** a text holds `a@b.com_c@d.org`
- **THEN** both addresses are masked
