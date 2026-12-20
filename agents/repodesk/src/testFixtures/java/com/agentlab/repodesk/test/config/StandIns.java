package com.agentlab.repodesk.test.config;

import static lombok.AccessLevel.PRIVATE;

import com.agentlab.platform.test.postgres.TestDatabase;
import com.agentlab.platform.test.wiremock.SharedWireMock;
import com.agentlab.repodesk.test.github.StandInGitHub;
import com.agentlab.repodesk.test.slack.StandInSlack;

import lombok.NoArgsConstructor;

import java.util.function.Function;
import java.util.stream.Stream;

import org.springframework.test.context.DynamicPropertyRegistry;

@NoArgsConstructor(access = PRIVATE)
public final class StandIns {

  public static void registerSlack(DynamicPropertyRegistry registry, StandInSlack slack) {
    registry.add("application.slack.api-url", slack::apiUrl);
    registry.add("application.slack.app-token", () -> StandInSlack.APP_TOKEN);
    registry.add("application.slack.bot-token", () -> StandInSlack.BOT_TOKEN);
    registry.add("application.slack.call-retry-delay", () -> "10ms");
  }

  public static void registerGitHub(DynamicPropertyRegistry registry, StandInGitHub gitHub) {
    registry.add("repodesk.repository", gitHub::repository);
    registry.add("application.clients.github.url", gitHub::url);
    registry.add("application.clients.github.token", () -> StandInGitHub.TOKEN);
  }

  public static void registerTypeSafe(DynamicPropertyRegistry registry) {
    registry.add("application.clients.typesafe.url", SharedWireMock::baseUrl);
    registry.add("application.clients.typesafe.read-timeout", () -> "300ms");
    registry.add("application.clients.typesafe.retry-delay", () -> "1ms");
  }

  public static void registerDatabase(DynamicPropertyRegistry registry, TestDatabase database) {
    database.settings().forEach((name, value) -> registry.add(name, () -> value));
  }

  public static String[] arguments(TestDatabase database, String... more) {
    return Stream.of(Stream.of("--server.port=0"), database.arguments(), Stream.of(more))
        .flatMap(Function.identity())
        .toArray(String[]::new);
  }

  public static void registerModel(DynamicPropertyRegistry registry) {
    registry.add("spring.ai.anthropic.base-url", SharedWireMock::baseUrl);
    registry.add("spring.ai.anthropic.api-key", () -> "test-key-not-real");
    registry.add("agentlab.model.retry.delay", () -> "1ms");
    registry.add("agentlab.model.retry.max-delay", () -> "1ms");
  }
}
