package com.agentlab.newsdesk.test.config;

import static lombok.AccessLevel.PRIVATE;

import com.agentlab.platform.test.wiremock.SharedWireMock;

import lombok.NoArgsConstructor;

import org.springframework.test.context.DynamicPropertyRegistry;

@NoArgsConstructor(access = PRIVATE)
public final class WireMockProperties {

  public static void register(DynamicPropertyRegistry registry) {
    registry.add("spring.ai.anthropic.base-url", SharedWireMock::baseUrl);
    registry.add("spring.ai.anthropic.api-key", () -> "test-key-not-real");
    registry.add("spring.ai.anthropic.max-retries", () -> 0);
    registry.add("agentlab.model.retry.delay", () -> "1ms");
    registry.add("agentlab.model.retry.max-delay", () -> "1ms");
  }
}
