## 1. Domain

- [x] 1.1 `PlaceMatcher` unit tests first (no qualifier picks the largest population, qualifier by country code, by country, by region, tie keeps order, no match), then the code
- [x] 1.2 `WeatherLookup` unit tests first (no date gives current, forecast range edges, archive range edges, out of range both sides, blank place, source built from the resolved place and the reading's fetch time), then the code with `WeatherProvider`, `WeatherSource`, readings and exceptions

## 2. Infrastructure

- [x] 2.1 Open-Meteo adapter integration tests first against WireMock (geocode, current, forecast day, archive day, no results, 400, 5xx retried, missing values, a name with `+` or `{}`), then the adapter
- [x] 2.2 Caches for geocoding, current and day readings, with an integration test that a repeat call is served once
- [x] 2.3 `weather` tool, tool result mapping, error rules for the new exceptions, unknown-tool list
- [x] 2.4 `weather` source in the API, with a controller integration test
- [x] 2.5 Prompt `research-system` v3, selected in config

## 3. Business tests

- [x] 3.1 A weather question answered with a citation to the weather source showing the resolved place; a place with no match answered with an `AGL-RES-0102` result and the run continuing
