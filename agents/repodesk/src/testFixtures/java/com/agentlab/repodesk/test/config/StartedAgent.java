package com.agentlab.repodesk.test.config;

import com.agentlab.platform.slack.test.StandInSlack;
import com.agentlab.platform.test.postgres.TestDatabase;
import com.agentlab.platform.test.wiremock.SharedWireMock;
import com.agentlab.repodesk.RepodeskApplication;
import com.agentlab.repodesk.test.github.StandInGitHub;
import com.agentlab.repodesk.test.slack.WorkThreads;
import com.agentlab.repodesk.test.typesafe.JevStubs;

import java.time.Clock;
import java.util.stream.Stream;

import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.context.support.GenericApplicationContext;

public record StartedAgent(ConfigurableApplicationContext context, WorkThreads work)
    implements AutoCloseable {

  public static StartedAgent start(
      TestDatabase database, StandInSlack slack, StandInGitHub gitHub, Clock clock) {
    return start(
        database,
        slack,
        gitHub,
        clock,
        new WorkThreads(),
        "--application.clients.typesafe.url=" + SharedWireMock.baseUrl(),
        "--application.clients.typesafe.api-key=" + JevStubs.API_KEY,
        "--spring.ai.anthropic.base-url=" + SharedWireMock.baseUrl(),
        "--spring.ai.anthropic.api-key=test-key-not-real");
  }

  public static StartedAgent start(
      TestDatabase database,
      StandInSlack slack,
      StandInGitHub gitHub,
      Clock clock,
      WorkThreads work,
      String... models) {
    var standIns =
        StandIns.arguments(
            database,
            "--management.otlp.metrics.export.enabled=false",
            "--repodesk.repository=" + gitHub.repository(),
            "--repodesk.spending.daily-cap=5",
            "--application.clients.github.url=" + gitHub.url(),
            "--application.clients.github.token=" + StandInGitHub.TOKEN,
            "--application.slack.api-url=" + slack.apiUrl(),
            "--application.slack.app-token=" + StandInSlack.APP_TOKEN,
            "--application.slack.bot-token=" + StandInSlack.BOT_TOKEN,
            "--application.slack.call-retry-delay=10ms");
    var context =
        new SpringApplicationBuilder(RepodeskApplication.class)
            .initializers(starting -> {
              var beans = (GenericApplicationContext) starting;
              beans.registerBean(
                  "clockOfTheTest", Clock.class, () -> clock, bean -> bean.setPrimary(true));
              beans.registerBean(
                  "workThreads", WorkThreads.class, () -> work, bean -> bean.setPrimary(true));
            })
            .run(Stream.of(standIns, models).flatMap(Stream::of).toArray(String[]::new));
    return new StartedAgent(context, work);
  }

  @Override
  public void close() {
    context.close();
  }
}
