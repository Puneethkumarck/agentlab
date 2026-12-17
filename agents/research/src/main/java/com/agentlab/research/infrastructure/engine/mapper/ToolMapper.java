package com.agentlab.research.infrastructure.engine.mapper;

import com.agentlab.research.domain.exchange.RateQuote;
import com.agentlab.research.domain.report.Citation;
import com.agentlab.research.domain.report.FinalAnswer;
import com.agentlab.research.domain.weather.CurrentConditions;
import com.agentlab.research.domain.weather.DailyWeather;
import com.agentlab.research.domain.weather.GeoPlace;
import com.agentlab.research.domain.weather.WeatherConditions;
import com.agentlab.research.domain.weather.WeatherRead;
import com.agentlab.research.domain.wikipedia.PageRead;
import com.agentlab.research.domain.wikipedia.WikipediaHit;
import com.agentlab.research.infrastructure.engine.ExchangeRateToolResult;
import com.agentlab.research.infrastructure.engine.FinalAnswerArguments;
import com.agentlab.research.infrastructure.engine.WeatherToolResult;
import com.agentlab.research.infrastructure.engine.WikipediaPageToolResult;
import com.agentlab.research.infrastructure.engine.WikipediaSearchToolResult;

import java.math.BigDecimal;
import java.util.List;

import org.jspecify.annotations.Nullable;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(imports = WeatherConditions.class)
public interface ToolMapper {

  @Mapping(target = "answer", source = "answer", defaultValue = "")
  @Mapping(
      target = "citations",
      source = "citations",
      defaultExpression = "java(java.util.List.of())")
  @Mapping(
      target = "missingPart",
      expression =
          "java(arguments.notAnswerable() == null || arguments.notAnswerable().isBlank() ? null : arguments.notAnswerable().strip())")
  FinalAnswer toDomain(FinalAnswerArguments arguments);

  default Citation toCitation(Integer source) {
    return new Citation(source);
  }

  default WeatherToolResult toToolResult(int index, WeatherRead weather) {
    var place = weather.source().place();
    return switch (weather.reading()) {
      case CurrentConditions now -> toCurrentResult(index, place, now);
      case DailyWeather day -> toDayResult(index, place, day);
    };
  }

  @Mapping(target = "source", source = "index")
  @Mapping(target = "place", expression = "java(place.label())")
  @Mapping(target = "latitude", source = "place.latitude")
  @Mapping(target = "longitude", source = "place.longitude")
  @Mapping(target = "timezone", source = "now.timezone")
  @Mapping(target = "time", source = "now.time")
  @Mapping(target = "date", ignore = true)
  @Mapping(
      target = "conditions",
      expression = "java(WeatherConditions.describe(now.weatherCode()))")
  @Mapping(target = "temperatureC", source = "now.temperatureC")
  @Mapping(target = "maxTemperatureC", ignore = true)
  @Mapping(target = "minTemperatureC", ignore = true)
  @Mapping(target = "precipitationMm", source = "now.precipitationMm")
  @Mapping(target = "windSpeedKmh", source = "now.windSpeedKmh")
  WeatherToolResult toCurrentResult(int index, GeoPlace place, CurrentConditions now);

  @Mapping(target = "source", source = "index")
  @Mapping(target = "place", expression = "java(place.label())")
  @Mapping(target = "latitude", source = "place.latitude")
  @Mapping(target = "longitude", source = "place.longitude")
  @Mapping(target = "timezone", source = "day.timezone")
  @Mapping(target = "time", ignore = true)
  @Mapping(target = "date", source = "day.date")
  @Mapping(
      target = "conditions",
      expression = "java(WeatherConditions.describe(day.weatherCode()))")
  @Mapping(target = "temperatureC", ignore = true)
  @Mapping(target = "maxTemperatureC", source = "day.maxTemperatureC")
  @Mapping(target = "minTemperatureC", source = "day.minTemperatureC")
  @Mapping(target = "precipitationMm", source = "day.precipitationMm")
  @Mapping(target = "windSpeedKmh", ignore = true)
  WeatherToolResult toDayResult(int index, GeoPlace place, DailyWeather day);

  List<WikipediaSearchToolResult> toSearchResults(List<WikipediaHit> hits);

  WikipediaSearchToolResult toSearchResult(WikipediaHit hit);

  @Mapping(target = "source", source = "index")
  @Mapping(target = "title", source = "page.source.title")
  @Mapping(target = "url", source = "page.source.url")
  @Mapping(target = "revisionId", source = "page.source.revisionId")
  @Mapping(target = "extract", source = "page.extract.text")
  @Mapping(target = "truncated", source = "page.extract.truncated")
  WikipediaPageToolResult toToolResult(int index, PageRead page);

  @Mapping(target = "source", source = "index")
  @Mapping(target = "pair", expression = "java(quote.source().pair().toString())")
  @Mapping(target = "rate", source = "quote.source.rate")
  @Mapping(target = "rateDate", source = "quote.source.rateDate")
  ExchangeRateToolResult toToolResult(
      int index, RateQuote quote, @Nullable BigDecimal amount, @Nullable BigDecimal converted);
}
