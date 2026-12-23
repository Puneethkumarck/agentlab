package com.agentlab.regulation.test.config;

import com.agentlab.platform.test.postgres.SharedPostgres;
import com.agentlab.platform.test.postgres.TestDatabase;
import com.agentlab.regulation.RegulationApplication;
import com.agentlab.regulation.api.model.ActsResponse;
import com.agentlab.regulation.api.model.ApiError;
import com.agentlab.regulation.api.model.AskQuestionRequest;
import com.agentlab.regulation.api.model.QuestionResponse;
import com.agentlab.regulation.api.model.SearchRequest;
import com.agentlab.regulation.api.model.SearchResponse;

import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;

import java.util.List;
import java.util.function.Consumer;
import java.util.stream.Stream;

import org.jspecify.annotations.Nullable;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.context.event.ApplicationStartedEvent;
import org.springframework.context.ApplicationListener;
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

  public static OtherVariant startOn(
      TestDatabase database, String variant, Consumer<OtherVariant> beforeItIsReady) {
    ApplicationListener<ApplicationStartedEvent> early =
        started -> beforeItIsReady.accept(new OtherVariant(started.getApplicationContext()));
    return new OtherVariant(
        contextOn(
            new SpringApplicationBuilder(RegulationApplication.class).listeners(early),
            database,
            "--regulation.variant=" + variant));
  }

  public static ConfigurableApplicationContext contextOn(TestDatabase database, String... more) {
    return contextOn(new SpringApplicationBuilder(RegulationApplication.class), database, more);
  }

  private static ConfigurableApplicationContext contextOn(
      SpringApplicationBuilder agent, TestDatabase database, String... more) {
    var settings =
        Stream.of(
            "--server.port=0",
            "--server.address=127.0.0.1",
            "--spring.profiles.active=test",
            "--management.otlp.metrics.export.enabled=false");
    return agent.run(
        Stream.of(
                settings,
                Stream.of(ScriptedModel.settings()),
                database.arguments(),
                withACorpus(more))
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

  public ResponseEntity<ApiError> refused(
      String question, @Nullable String savedRunId, String... acts) {
    return post(new AskQuestionRequest(question, List.of(acts), savedRunId))
        .toEntity(ApiError.class);
  }

  public ResponseEntity<ApiError> refusedSearch(String words) {
    return search(words).toEntity(ApiError.class);
  }

  public SearchResponse searchFor(String words) {
    return search(words).body(SearchResponse.class);
  }

  public List<ResponseEntity<ApiError>> refusedReads() {
    return List.of(
        refusedSearch("lantern"),
        client().get().uri("/v1/acts").retrieve().toEntity(ApiError.class));
  }

  public ActsResponse acts() {
    return client().get().uri("/v1/acts").retrieve().body(ActsResponse.class);
  }

  private RestClient.ResponseSpec search(String words) {
    return post("/v1/searches", new SearchRequest(words, List.of()));
  }

  private RestClient.ResponseSpec post(AskQuestionRequest request) {
    agent.getBean(CircuitBreaker.class).reset();
    return post("/v1/questions", request);
  }

  private RestClient.ResponseSpec post(String path, Object request) {
    return client()
        .post()
        .uri(path)
        .contentType(MediaType.APPLICATION_JSON)
        .body(request)
        .retrieve();
  }

  private RestClient client() {
    return RestClient.builder()
        .baseUrl(
            "http://127.0.0.1:" + agent.getEnvironment().getRequiredProperty("local.server.port"))
        .defaultStatusHandler(status -> true, (sent, response) -> {})
        .build();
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
