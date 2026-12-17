package com.agentlab.research.domain.weather;

import java.time.LocalDate;
import java.util.List;

public interface WeatherProvider {

  String name();

  List<GeoPlace> geocode(String name);

  CurrentConditions current(GeoPlace place);

  DailyWeather forecastDay(GeoPlace place, LocalDate date);

  DailyWeather archiveDay(GeoPlace place, LocalDate date);
}
