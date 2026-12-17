## Why

Spec #1 gives the research agent three sources. Wikipedia and exchange rates exist; weather does not. Issue #6 asks for a `weather(place, date?)` tool. It resolves a place name itself and records which place it used, so a wrong match is visible in the source.

## What Changes

- `weather(place, date?)`:
  - geocodes the name through Open-Meteo;
  - returns current conditions with no date, or one day's readings for a date from 1940 to 16 days ahead;
  - adds a weather source naming the resolved place, its country and coordinates.
- The match and the endpoint are chosen in domain code:
  - a `"name, qualifier"` input filters the matches by country code, country or region, and the most-populated match wins;
  - from 92 days ago to 16 days ahead the forecast endpoint is used, and earlier dates use the archive;
  - any other date is an invalid argument.
- No geocoding match is a coded tool error result (`AGL-RES-0102`). A date out of range is `AGL-RES-0101`.
- Each Open-Meteo call has a timeout and a Caffeine cache with its own TTL.
- The API's sources gain the `weather` kind.
- The system prompt goes to v3, which names the weather tool.

## Capabilities

### New Capabilities

None.

### Modified Capabilities
- `research-api`: weather tool and weather sources.

## Impact

`agents/research`: domain weather logic and port, the Open-Meteo adapter, the tool, the API source model, the prompt, and tests at each tier.
