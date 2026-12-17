package com.agentlab.research.test.config;

import static lombok.AccessLevel.PRIVATE;

import com.agentlab.platform.test.wiremock.SharedWireMock;
import com.agentlab.research.test.stubs.frankfurter.FrankfurterStubs;
import com.agentlab.research.test.stubs.openmeteo.OpenMeteoStubs;
import com.agentlab.research.test.stubs.wikipedia.WikipediaStubs;

import lombok.NoArgsConstructor;

import org.springframework.test.context.DynamicPropertyRegistry;

@NoArgsConstructor(access = PRIVATE)
public final class WireMockProperties {

  public static void register(DynamicPropertyRegistry registry) {
    registry.add("spring.ai.anthropic.base-url", SharedWireMock::baseUrl);
    registry.add("spring.ai.anthropic.api-key", () -> "test-key-not-real");
    registry.add("spring.ai.anthropic.max-retries", () -> 0);
    registry.add("research.model.retry.delay", () -> "1ms");
    registry.add("research.model.retry.max-delay", () -> "1ms");
    registry.add(
        "application.clients.frankfurter.url",
        () -> SharedWireMock.baseUrl() + FrankfurterStubs.BASE_PATH);
    registry.add(
        "application.clients.wikipedia.url",
        () -> SharedWireMock.baseUrl() + WikipediaStubs.BASE_PATH);
    registry.add(
        "application.clients.open-meteo.geocoding-url",
        () -> SharedWireMock.baseUrl() + OpenMeteoStubs.GEOCODING_PATH);
    registry.add(
        "application.clients.open-meteo.forecast-url",
        () -> SharedWireMock.baseUrl() + OpenMeteoStubs.FORECAST_PATH);
    registry.add(
        "application.clients.open-meteo.archive-url",
        () -> SharedWireMock.baseUrl() + OpenMeteoStubs.ARCHIVE_PATH);
  }
}
