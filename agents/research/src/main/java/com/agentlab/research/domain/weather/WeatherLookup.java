package com.agentlab.research.domain.weather;

import com.agentlab.research.domain.exceptions.InvalidToolArgumentException;
import com.agentlab.research.domain.report.WeatherSource;

import lombok.RequiredArgsConstructor;

import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneOffset;

import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class WeatherLookup {

  static final LocalDate EARLIEST = LocalDate.of(1940, 1, 1);
  static final int FORECAST_PAST_DAYS = 92;
  static final int FORECAST_AHEAD_DAYS = 14;

  private final WeatherProvider provider;
  private final Clock clock;

  public WeatherRead read(@Nullable String place, @Nullable LocalDate date) {
    if (place == null || PlaceMatcher.name(place).isEmpty()) {
      throw InvalidToolArgumentException.blank("place");
    }
    var today = LocalDate.ofInstant(clock.instant(), ZoneOffset.UTC);
    var latest = today.plusDays(FORECAST_AHEAD_DAYS);
    if (date != null && (date.isBefore(EARLIEST) || date.isAfter(latest))) {
      throw InvalidToolArgumentException.dateOutOfRange(date, EARLIEST, latest);
    }
    var resolved = PlaceMatcher.choose(place, provider.geocode(PlaceMatcher.name(place)));
    WeatherReading reading;
    if (date == null) {
      reading = provider.current(resolved);
    } else if (date.isBefore(today.minusDays(FORECAST_PAST_DAYS))) {
      reading = provider.archiveDay(resolved, date);
    } else {
      reading = provider.forecastDay(resolved, date);
    }
    return new WeatherRead(
        new WeatherSource(provider.name(), resolved, date, reading.fetchedAt()), reading);
  }
}
