package com.agentlab.research.infrastructure.engine.mapper;

import com.agentlab.research.domain.exchange.RateQuote;
import com.agentlab.research.domain.report.Citation;
import com.agentlab.research.domain.report.FinalAnswer;
import com.agentlab.research.domain.weather.CurrentConditions;
import com.agentlab.research.domain.weather.DailyWeather;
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

@Mapper
public interface ToolMapper {

  @Mapping(target = "answer", source = "answer", defaultValue = "")
  @Mapping(
      target = "citations",
      source = "citations",
      defaultExpression = "java(java.util.List.of())")
  FinalAnswer toDomain(FinalAnswerArguments arguments);

  default Citation toCitation(Integer source) {
    return new Citation(source);
  }

  default WeatherToolResult toToolResult(int index, WeatherRead weather) {
    var place = weather.source().place();
    return switch (weather.reading()) {
      case CurrentConditions now ->
          new WeatherToolResult(
              index,
              place.label(),
              place.latitude(),
              place.longitude(),
              now.timezone(),
              now.time(),
              null,
              now.temperatureC(),
              null,
              null,
              now.precipitationMm(),
              now.windSpeedKmh(),
              now.weatherCode());
      case DailyWeather day ->
          new WeatherToolResult(
              index,
              place.label(),
              place.latitude(),
              place.longitude(),
              day.timezone(),
              null,
              day.date(),
              null,
              day.maxTemperatureC(),
              day.minTemperatureC(),
              day.precipitationMm(),
              null,
              day.weatherCode());
    };
  }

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
