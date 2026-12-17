package com.agentlab.research.infrastructure.engine;

import com.agentlab.research.domain.weather.WeatherLookup;
import com.agentlab.research.infrastructure.engine.mapper.ToolMapper;

import lombok.RequiredArgsConstructor;

import java.time.LocalDate;

import org.jspecify.annotations.Nullable;
import org.springframework.ai.chat.model.ToolContext;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class WeatherTool {

  public static final String NAME = "weather";

  private final WeatherLookup lookup;
  private final ToolMapper mapper;

  @Tool(
      name = NAME,
      description =
          "Gets the weather at a named place from Open-Meteo: current conditions with no date, or"
              + " one day's maximum and minimum temperature, precipitation and conditions for a"
              + " date from 1940-01-01 to 14 days ahead. Temperatures are in degrees Celsius,"
              + " precipitation in mm, wind in km/h. The result names the place it resolved; check"
              + " it is the place meant, and add the region or country after a comma when a name"
              + " is ambiguous. The result's source number is what final_answer cites. Do not use"
              + " it for climate averages or for exchange rates.")
  public WeatherToolResult weather(
      @ToolParam(
              description =
                  "Place name, optionally followed by a comma and its region or country, such as"
                      + " Lisbon or Paris, FR")
          String place,
      @ToolParam(required = false, description = "Date as YYYY-MM-DD; omit for current conditions")
          @Nullable LocalDate date,
      ToolContext context) {
    var weather = lookup.read(place, date);
    var index = ResearchRunContext.from(context).sources().add(weather.source());
    return mapper.toToolResult(index, weather);
  }
}
