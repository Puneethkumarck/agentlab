package com.agentlab.newsdesk.test.config;

import com.agentlab.newsdesk.NewsdeskApplication;
import com.agentlab.platform.slack.test.StandInSlack;
import com.agentlab.platform.test.postgres.TestDatabase;
import com.agentlab.platform.test.wiremock.SharedWireMock;

import java.time.Clock;
import java.util.stream.Stream;

import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.context.support.GenericApplicationContext;
import org.springframework.http.HttpStatusCode;
import org.springframework.web.client.RestClient;

public record StartedNewsdesk(ConfigurableApplicationContext context) implements AutoCloseable {

  public static final String CHANNEL = "C0NEWS001";

  public static StartedNewsdesk start(
      TestDatabase database, StandInSlack slack, String... settings) {
    return start(database, slack, Clock.systemUTC(), settings);
  }

  public static StartedNewsdesk start(
      TestDatabase database, StandInSlack slack, Clock clock, String... settings) {
    var standIns =
        Stream.of(
            "--server.port=0",
            "--management.otlp.metrics.export.enabled=false",
            "--spring.ai.anthropic.base-url=" + SharedWireMock.baseUrl(),
            "--spring.ai.anthropic.api-key=test-key-not-real",
            "--spring.ai.anthropic.max-retries=0",
            "--application.slack.api-url=" + slack.apiUrl());
    return new StartedNewsdesk(
        new SpringApplicationBuilder(NewsdeskApplication.class)
            .initializers(starting ->
                ((GenericApplicationContext) starting)
                    .registerBean(
                        "clockOfTheTest", Clock.class, () -> clock, bean -> bean.setPrimary(true)))
            .run(
                Stream.of(database.arguments(), standIns, Stream.of(settings))
                    .flatMap(arguments -> arguments)
                    .toArray(String[]::new)));
  }

  public HttpStatusCode answerToARequestWithoutADate() {
    var port = context.getEnvironment().getProperty("local.server.port");
    return RestClient.create("http://localhost:" + port)
        .post()
        .uri("/v1/digests")
        .header("Content-Type", "application/json")
        .body("{}")
        .exchange((_, reply) -> reply.getStatusCode());
  }

  @Override
  public void close() {
    context.close();
  }
}
