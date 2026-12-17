## ADDED Requirements

### Requirement: Weather tool
`weather(place, date?)` SHALL geocode the place name through Open-Meteo and SHALL add a weather source naming the resolved place, its region, country, country code and coordinates, the date asked for, and the fetch time. With no date it SHALL return current conditions. For a date from 92 days ago to 16 days ahead it SHALL use the forecast endpoint, and for earlier dates back to 1940-01-01 the archive endpoint.

#### Scenario: Weather question answered
- **WHEN** a person asks "What is the weather in Lisbon now?" and the model calls `weather` then `final_answer` citing source 0
- **THEN** the response is 200 `ANSWERED`, and source 0 is a weather source for Lisbon, Lisbon, PT with its coordinates

#### Scenario: Past date
- **WHEN** the model asks for a date more than 92 days ago and after 1939
- **THEN** the archive endpoint answers it

#### Scenario: Date out of range
- **WHEN** the model asks for a date before 1940 or more than 16 days ahead
- **THEN** the model receives a result with code `AGL-RES-0101`, and no weather endpoint is called

### Requirement: Place matching
The resolved place SHALL be the geocoding candidate with the largest population, after keeping only candidates whose country code, country or region matches the text after the first comma, when there is one.

#### Scenario: Ambiguous name
- **WHEN** the place is "Paris"
- **THEN** Paris, Île-de-France, FR is used, not Paris, Texas, US

#### Scenario: Qualified name
- **WHEN** the place is "Paris, Texas"
- **THEN** Paris, Texas, US is used

#### Scenario: No match
- **WHEN** geocoding returns no candidate for "Atlantis"
- **THEN** the model receives a result with code `AGL-RES-0102`, and the run continues

### Requirement: Weather timeouts and caching
Each Open-Meteo call SHALL have a connect and read timeout. Geocoding, current conditions and day readings SHALL each be cached per argument set with their own TTL.

#### Scenario: Repeated place
- **WHEN** the same place is geocoded twice within the TTL
- **THEN** Open-Meteo's geocoding endpoint is called once
