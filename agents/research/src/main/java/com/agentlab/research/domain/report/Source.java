package com.agentlab.research.domain.report;

public sealed interface Source permits ExchangeRateSource, WikipediaSource, WeatherSource {}
