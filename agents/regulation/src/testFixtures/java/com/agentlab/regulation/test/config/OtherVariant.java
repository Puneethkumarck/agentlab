package com.agentlab.regulation.test.config;

import com.agentlab.platform.test.postgres.SharedPostgres;
import com.agentlab.platform.test.postgres.TestDatabase;
import com.agentlab.platform.test.wiremock.SharedWireMock;
import com.agentlab.regulation.RegulationApplication;
import com.agentlab.regulation.api.model.ApiError;
import com.agentlab.regulation.api.model.AskQuestionRequest;
import com.agentlab.regulation.api.model.QuestionResponse;

import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;

import java.util.List;
import java.util.stream.Stream;

import org.jspecify.annotations.Nullable;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.client.RestClient;

@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
public final class OtherVariant implements AutoCloseable {

  private static final String CORPUS = "--regulation.corpus.directory=";

  private final ConfigurableApplicationContext agent;

  public static OtherVariant start(String variant) {
    return startOn(SharedPostgres.newDatabase(), variant);
  }

  public static OtherVariant startOn(TestDatabase database, String variant, String... more) {
    return new OtherVariant(
        contextOn(
            database,
            Stream.concat(Stream.of("--regulation.variant=" + variant), Stream.of(more))
                .toArray(String[]::new)));
  }

  public static ConfigurableApplicationContext contextOn(TestDatabase database, String... more) {
    var settings =
        Stream.of(
            "--server.port=0",
            "--server.address=127.0.0.1",
            "--spring.profiles.active=test",
            "--management.tracing.export.enabled=false",
            "--management.otlp.metrics.export.enabled=false",
            "--spring.ai.anthropic.base-url=" + SharedWireMock.baseUrl(),
            "--spring.ai.anthropic.api-key=test-key-not-real",
            "--spring.ai.anthropic.max-retries=0",
            "--agentlab.model.retry.delay=1ms",
            "--agentlab.model.retry.max-delay=1ms");
    return new SpringApplicationBuilder(RegulationApplication.class)
        .run(
            Stream.of(settings, database.arguments(), withACorpus(more))
                .flatMap(arguments -> arguments)
                .distinct()
                .toArray(String[]::new));
  }

  public static QuestionResponse askOnce(
      TestDatabase database,
      String variant,
      String question,
      @Nullable String savedRunId,
      @Nullable String act,
      String... more) {
    try (var agent = startOn(database, variant, more)) {
      return agent.ask(question, savedRunId, act == null ? new String[0] : new String[] {act});
    }
  }

  public QuestionResponse ask(String question) {
    return ask(question, null);
  }

  public QuestionResponse ask(String question, @Nullable String savedRunId, String... acts) {
    return post(new AskQuestionRequest(question, List.of(acts), savedRunId))
        .body(QuestionResponse.class);
  }

  public ResponseEntity<ApiError> refused(String question, String savedRunId, String... acts) {
    return post(new AskQuestionRequest(question, List.of(acts), savedRunId))
        .toEntity(ApiError.class);
  }

  private RestClient.ResponseSpec post(AskQuestionRequest request) {
    agent.getBean(CircuitBreaker.class).reset();
    return RestClient.builder()
        .baseUrl(
            "http://127.0.0.1:" + agent.getEnvironment().getRequiredProperty("local.server.port"))
        .defaultStatusHandler(status -> true, (sent, response) -> {})
        .build()
        .post()
        .uri("/v1/questions")
        .contentType(MediaType.APPLICATION_JSON)
        .body(request)
        .retrieve();
  }

  private static Stream<String> withACorpus(String... settings) {
    return Stream.of(settings).anyMatch(setting -> setting.startsWith(CORPUS))
        ? Stream.of(settings)
        : Stream.concat(Stream.of("--" + TestProperties.MADE_UP_ACT), Stream.of(settings));
  }

  @Override
  public void close() {
    agent.close();
  }
}
