package com.agentlab.regulation.test.config;

import static lombok.AccessLevel.PRIVATE;

import com.agentlab.platform.test.postgres.SharedPostgres;
import com.agentlab.platform.test.wiremock.SharedWireMock;

import lombok.NoArgsConstructor;

import org.springframework.test.context.DynamicPropertyRegistry;

@NoArgsConstructor(access = PRIVATE)
public final class TestProperties {

  public static final String MADE_UP_ACT = "regulation.corpus.directory=src/testFixtures/corpus";

  public static final String TWO_MADE_UP_ACTS =
      "regulation.corpus.directory=src/testFixtures/two-acts";
  public static final String POISONED_ACT =
      "regulation.corpus.directory=src/testFixtures/poisoned-act";

  public static final String COMMITTED_ACTS_ONLY =
      "regulation.corpus.local-directory=build/no-local-acts";

  public static void registerModel(DynamicPropertyRegistry registry) {
    registry.add("spring.ai.anthropic.base-url", SharedWireMock::baseUrl);
    registry.add("spring.ai.anthropic.api-key", () -> "test-key-not-real");
    registry.add("spring.ai.anthropic.max-retries", () -> 0);
    registry.add("agentlab.model.retry.delay", () -> "1ms");
    registry.add("agentlab.model.retry.max-delay", () -> "1ms");
  }

  public static void register(DynamicPropertyRegistry registry) {
    SharedPostgres.newDatabase()
        .settings()
        .forEach((name, value) -> registry.add(name, () -> value));
  }
}
