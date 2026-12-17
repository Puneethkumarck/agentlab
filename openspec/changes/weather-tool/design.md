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
  - geocoding: `https://geocoding-api.open-meteo.com/v1/search?name=&count=10&language=en`;
  - forecast: `https://api.open-meteo.com/v1/forecast`;
  - archive: `https://archive-api.open-meteo.com/v1/archive`.

  Every reading asks for `timezone=auto`, so times and dates are local to the place. Current conditions take `current=temperature_2m,precipitation,wind_speed_10m,weather_code`. A day takes `daily=temperature_2m_max,temperature_2m_min,precipitation_sum,weather_code` with `start_date=end_date=date`.
- **Place matching (domain, `PlaceMatcher`).**
  - The input is split at the first comma into a name and an optional qualifier. Only the name is geocoded.
  - The qualifier keeps candidates whose country code, country or region (`admin1`) equals it, ignoring case.
  - The candidate with the largest population wins, and a tie keeps Open-Meteo's order.
  - No candidate left means the place is not found.
  - This makes "Paris" pick Paris, France (larger than Paris, Texas), while "Paris, Texas" and "Paris, US" pick the Texan one.
- **Endpoint by date (domain, `WeatherLookup`).** `today` is the UTC date from the injected clock:
  - no date: current conditions;
  - `today-92 ≤ date ≤ today+16`: the forecast endpoint;
  - `1940-01-01 ≤ date < today-92`: the archive endpoint;
  - otherwise: `InvalidToolArgumentException.dateOutOfRange`, which gives `AGL-RES-0101`.

  The UTC day can differ from the place's local day near midnight. That is accepted: the range edges are wide.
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
- **Prompt `research-system` v3** adds `weather`, with when not to use it.
