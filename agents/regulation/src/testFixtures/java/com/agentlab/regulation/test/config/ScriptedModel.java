package com.agentlab.regulation.test.config;

import static lombok.AccessLevel.PRIVATE;

import com.agentlab.platform.test.wiremock.SharedWireMock;

import lombok.NoArgsConstructor;

@NoArgsConstructor(access = PRIVATE)
public final class ScriptedModel {

  public static String[] settings() {
    return new String[] {
      "--spring.ai.anthropic.base-url=" + SharedWireMock.baseUrl(),
      "--spring.ai.anthropic.api-key=test-key-not-real",
      "--spring.ai.anthropic.max-retries=0",
      "--agentlab.model.retry.delay=1ms",
      "--agentlab.model.retry.max-delay=1ms",
      "--management.tracing.export.enabled=false"
    };
  }
}
