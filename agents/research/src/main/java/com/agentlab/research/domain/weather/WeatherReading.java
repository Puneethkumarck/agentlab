package com.agentlab.research.domain.weather;

import java.time.Instant;

public sealed interface WeatherReading permits CurrentConditions, DailyWeather {

  Instant fetchedAt();
}
