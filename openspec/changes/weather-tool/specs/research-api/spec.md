## ADDED Requirements

### Requirement: Weather tool
`weather(place, date?)` SHALL geocode the place name through Open-Meteo and SHALL add a weather source naming the resolved place, its region, country, country code and coordinates, the date asked for, and the fetch time. With no date it SHALL return current conditions. For a date from 92 days ago to 14 days ahead it SHALL use the forecast endpoint, and for earlier dates back to 1940-01-01 the archive endpoint. The issue named 16 days, but Open-Meteo's forecast ends sooner (see the design).

#### Scenario: Weather question answered
- **WHEN** a person asks "What is the weather in Lisbon now?" and the model calls `weather` then `final_answer` citing source 0
- **THEN** the response is 200 `ANSWERED`, and source 0 is a weather source for Lisbon, Lisbon, PT with its coordinates

#### Scenario: Past date
- **WHEN** the model asks for a date more than 92 days ago and after 1939
- **THEN** the archive endpoint answers it

#### Scenario: Date out of range
- **WHEN** the model asks for a date before 1940 or more than 14 days ahead
- **THEN** the model receives a result with code `AGL-RES-0101`, and no weather endpoint is called

### Requirement: Readable conditions and today's date
Each weather reading SHALL carry a plain-language description of its WMO weather code. The question prompt SHALL state today's UTC date.

#### Scenario: Weather code described
- **WHEN** a day's weather code is 61
- **THEN** the tool result says "slight rain"

#### Scenario: Relative date
- **WHEN** a person asks about tomorrow
- **THEN** the model's question prompt starts with today's UTC date

### Requirement: Place matching
Candidates whose name equals the name asked for, ignoring case and accents, SHALL be preferred over fuzzy matches. Each comma-separated qualifier after the name SHALL match the candidate's country code (with UK, USA and Turkey as aliases), country, or the leading words of its region. Among the candidates left, the one with the largest population SHALL be resolved.

#### Scenario: Ambiguous name
- **WHEN** the place is "Paris"
- **THEN** Paris, Île-de-France, FR is used, not Paris, Texas, US

#### Scenario: Qualified name
- **WHEN** the place is "Paris, Texas"
- **THEN** Paris, Texas, US is used

#### Scenario: Own label as input
- **WHEN** the place is "Paris, Texas, US", the label the tool returns
- **THEN** Paris, Texas, US is used

#### Scenario: Exact name beats a larger fuzzy match
- **WHEN** the place is "Bari" and geocoding also returns the larger Barinas
- **THEN** Bari is used

#### Scenario: No match
- **WHEN** geocoding returns no candidate for "Atlantis"
- **THEN** the model receives a result with code `AGL-RES-0102`, and the run continues

### Requirement: Weather timeouts and caching
Each Open-Meteo call SHALL have a connect and read timeout. Geocoding, current conditions and day readings SHALL each be cached per argument set with their own TTL.

#### Scenario: Repeated place
- **WHEN** the same place is geocoded twice within the TTL
- **THEN** Open-Meteo's geocoding endpoint is called once
