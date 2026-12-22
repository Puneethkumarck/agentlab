package com.agentlab.regulation.test.config;

import com.agentlab.platform.test.postgres.SharedPostgres;
import com.agentlab.platform.test.wiremock.SharedWireMock;
import com.agentlab.regulation.RegulationApplication;
import com.agentlab.regulation.api.model.AskQuestionRequest;
import com.agentlab.regulation.api.model.QuestionResponse;

import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;

import java.util.List;
import java.util.stream.Stream;

import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.http.MediaType;
import org.springframework.web.client.RestClient;

@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
public final class OtherVariant implements AutoCloseable {

  private final ConfigurableApplicationContext agent;

  public static OtherVariant start(String variant) {
    var settings =
        Stream.of(
            "--server.port=0",
            "--spring.profiles.active=test",
            "--management.tracing.export.enabled=false",
            "--management.otlp.metrics.export.enabled=false",
            "--spring.ai.anthropic.base-url=" + SharedWireMock.baseUrl(),
            "--spring.ai.anthropic.api-key=test-key-not-real",
            "--spring.ai.anthropic.max-retries=0",
            "--agentlab.model.retry.delay=1ms",
            "--agentlab.model.retry.max-delay=1ms",
            "--" + TestProperties.MADE_UP_ACT,
            "--regulation.variant=" + variant);
    return new OtherVariant(
        new SpringApplicationBuilder(RegulationApplication.class)
            .run(
                Stream.concat(settings, SharedPostgres.newDatabase().arguments())
                    .toArray(String[]::new)));
  }

  public QuestionResponse ask(String question) {
    agent.getBean(CircuitBreaker.class).reset();
    return RestClient.create(
            "http://localhost:" + agent.getEnvironment().getRequiredProperty("local.server.port"))
        .post()
        .uri("/v1/questions")
        .contentType(MediaType.APPLICATION_JSON)
        .body(new AskQuestionRequest(question, List.of()))
        .retrieve()
        .body(QuestionResponse.class);
  }

  @Override
  public void close() {
    agent.close();
  }
}
