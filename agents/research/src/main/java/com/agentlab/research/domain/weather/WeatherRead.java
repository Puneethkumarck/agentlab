package com.agentlab.research.domain.weather;

import com.agentlab.research.domain.report.WeatherSource;

public record WeatherRead(WeatherSource source, WeatherReading reading) {}
