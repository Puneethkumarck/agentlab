## Context

#5 built the pattern this follows:
- domain lookups over a provider port;
- adapters on `RestClient` with `@Retryable` and `@Cacheable`;
- the adapter stamps `fetchedAt` into the cached value;
- model-supplied values go in as URI variables;
- `ToolErrorProcessor` maps domain exceptions to `AGL-RES-01NN` results.

## Goals / Non-Goals

**Goals:** answer a weather question for a named place and a date, citing a source that shows the resolved place.

**Non-Goals:**
- multi-day ranges, hourly data and units other than metric;
- not found and repair (#7);
- tool output fencing (#10).

## Decisions

- **Open-Meteo endpoints.** Three base URLs, configured under `application.clients.open-meteo`:
  - geocoding: `https://geocoding-api.open-meteo.com/v1/search?name=&count=100&language=en`, the maximum, so the qualifier filter has enough candidates;
  - forecast: `https://api.open-meteo.com/v1/forecast`;
  - archive: `https://archive-api.open-meteo.com/v1/archive`.

  Every reading asks for `timezone=auto`, so times and dates are local to the place. Current conditions take `current=temperature_2m,precipitation,wind_speed_10m,weather_code`. A day takes `daily=temperature_2m_max,temperature_2m_min,precipitation_sum,weather_code` with `start_date=end_date=date`.
- **Place matching (domain, `PlaceMatcher`).**
  - The input is split at the first comma into a name and optional comma-separated qualifiers. Only the name is geocoded. A name left empty, as in `", FR"`, is an invalid argument.
  - Open-Meteo matches names by prefix, so candidates whose name equals the asked name (case and accents ignored) are kept when there are any. Otherwise "Bari" would resolve to the larger Barinas.
  - Every qualifier must match the candidate's country code (UK, USA and Turkey map to GB, US and TR), its country, or the leading words of its region (`Île-de-France` matches `Île-de-France Region`). This accepts the tool's own label, `Paris, Texas, US`, as input.
  - Candidates without a country name are kept and labelled by country code.
  - The candidate with the largest population wins, and a tie keeps Open-Meteo's order.
  - No candidate left means the place is not found.
  - This makes "Paris" pick Paris, France (larger than Paris, Texas), while "Paris, Texas" and "Paris, US" pick the Texan one.
- **Endpoint by date (domain, `WeatherLookup`).** `today` is the UTC date from the injected clock:
  - no date: current conditions;
  - `today-92 ≤ date ≤ today+14`: the forecast endpoint. Open-Meteo's forecast ends at today+15 (UTC), and places behind UTC have no values for that last day;
  - `1940-01-01 ≤ date < today-92`: the archive endpoint;
  - otherwise: `InvalidToolArgumentException.dateOutOfRange`, which gives `AGL-RES-0101`.

  The UTC day can differ from the place's local day near midnight; the forward edge keeps one day of margin for that. A null precipitation sum, as the archive returns for 1940-01-01, is kept as null; a missing temperature or weather code makes the day unusable (0105).
- **Port.**
  - `WeatherProvider` has `name()`, `geocode(name)`, `current(place)`, `forecastDay(place, date)` and `archiveDay(place, date)`.
  - Readings carry `fetchedAt`, stamped by the adapter.
  - The domain readings are `CurrentConditions` and `DailyWeather`, under a sealed `WeatherReading`.
- **Source.**
  - `WeatherSource(provider, place, date, fetchedAt)`. `place` holds the name, region, country, country code, latitude and longitude. `date` is null for current conditions.
  - The API gets a `weather` source kind with a `place` label such as `Paris, Île-de-France, FR`, plus the coordinates and the date.
- **Errors.**
  - `PlaceNotFoundException` gives 0102, with advice to check the spelling or add the country.
  - An Open-Meteo 4xx is `OpenMeteoClientException` (0104). 5xx, 429 or a timeout is `OpenMeteoServerException` (0103), retried. A body without the requested values is `OpenMeteoResponseException` (0105).
- **Caches.**
  - `geocoding`: 1 day.
  - `weather-current`: 10 minutes.
  - `weather-forecast-day`: 1 hour, and `weather-archive-day`: 1 day. They are separate caches, because a cache key holds only the arguments, which are the same for both methods.
- **Prompts.** `research-system` v3 adds `weather` and when not to use it. `research-question` v2 states today's UTC date (AG-M9), so the model can turn "tomorrow" into a date.
- **Conditions.** Domain code turns the WMO weather code into words (`WeatherConditions`), so the model never interprets a raw code (AG-H3).
- **Client errors.** Open-Meteo's 400 `reason`, cut to 200 characters, goes into the 0104 message, so the model knows what to change.
