package com.agentlab.newsdesk.test.config;

import static lombok.AccessLevel.PRIVATE;

import com.agentlab.platform.test.postgres.SharedPostgres;
import com.agentlab.platform.test.wiremock.SharedWireMock;

import lombok.NoArgsConstructor;

import org.springframework.test.context.DynamicPropertyRegistry;

@NoArgsConstructor(access = PRIVATE)
public final class WireMockProperties {

  public static void registerDatabase(DynamicPropertyRegistry registry) {
    SharedPostgres.newDatabase()
        .settings()
        .forEach((name, value) -> registry.add(name, () -> value));
  }

  public static void register(DynamicPropertyRegistry registry) {
    registry.add("spring.ai.anthropic.base-url", SharedWireMock::baseUrl);
    registry.add("spring.ai.anthropic.api-key", () -> "test-key-not-real");
    registry.add("spring.ai.anthropic.max-retries", () -> 0);
    registry.add("application.schedule.sendDailyDigest.initial-delay", () -> "PT24H");
    registry.add("agentlab.model.retry.delay", () -> "1ms");
    registry.add("agentlab.model.retry.max-delay", () -> "1ms");
  }
}
