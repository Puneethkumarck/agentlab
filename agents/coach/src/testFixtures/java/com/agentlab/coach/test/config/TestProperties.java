package com.agentlab.coach.test.config;

import static lombok.AccessLevel.PRIVATE;

import com.agentlab.platform.test.postgres.SharedPostgres;
import com.agentlab.platform.test.postgres.TestDatabase;
import com.agentlab.platform.test.wiremock.SharedWireMock;

import lombok.NoArgsConstructor;

import java.util.HashMap;
import java.util.Map;
import java.util.stream.Stream;

import org.springframework.test.context.DynamicPropertyRegistry;

@NoArgsConstructor(access = PRIVATE)
public final class TestProperties {

  public static void register(DynamicPropertyRegistry registry) {
    settings(SharedPostgres.newDatabase())
        .forEach((name, value) -> registry.add(name, () -> value));
  }

  public static void registerModel(DynamicPropertyRegistry registry) {
    model().forEach((name, value) -> registry.add(name, () -> value));
  }

  public static String[] arguments(TestDatabase database) {
    return Stream.of(settings(database), model())
        .flatMap(settings -> settings.entrySet().stream())
        .map(setting -> "--" + setting.getKey() + "=" + setting.getValue())
        .toArray(String[]::new);
  }

  public static String[] modelArguments() {
    return model().entrySet().stream()
        .map(setting -> "--" + setting.getKey() + "=" + setting.getValue())
        .toArray(String[]::new);
  }

  private static Map<String, String> settings(TestDatabase database) {
    var settings = new HashMap<>(database.settings());
    settings.put("coach.course.file", "src/testFixtures/course/kites.yaml");
    return settings;
  }

  private static Map<String, String> model() {
    return Map.of(
        "spring.ai.anthropic.base-url", SharedWireMock.baseUrl(),
        "spring.ai.anthropic.api-key", "test-key-not-real",
        "spring.ai.anthropic.max-retries", "0",
        "agentlab.model.retry.delay", "1ms",
        "agentlab.model.retry.max-delay", "1ms");
  }
}
