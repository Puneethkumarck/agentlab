package com.agentlab.newsdesk.test.config;

import com.agentlab.newsdesk.NewsdeskApplication;
import com.agentlab.platform.slack.test.StandInSlack;
import com.agentlab.platform.test.postgres.TestDatabase;

import java.util.stream.Stream;

import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.http.HttpStatusCode;
import org.springframework.web.client.RestClient;

public record StartedNewsdesk(ConfigurableApplicationContext context) implements AutoCloseable {

  public static final String CHANNEL = "C0NEWS001";

  public static StartedNewsdesk start(
      TestDatabase database, StandInSlack slack, String... slackSettings) {
    return new StartedNewsdesk(
        new SpringApplicationBuilder(NewsdeskApplication.class)
            .run(
                Stream.of(
                        database.arguments(),
                        Stream.of(
                            "--server.port=0",
                            "--management.otlp.metrics.export.enabled=false",
                            "--spring.ai.anthropic.api-key=test-key-not-real",
                            "--application.slack.api-url=" + slack.apiUrl()),
                        Stream.of(slackSettings))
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
