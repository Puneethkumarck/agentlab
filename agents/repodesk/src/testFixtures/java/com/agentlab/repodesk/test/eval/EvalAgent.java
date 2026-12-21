package com.agentlab.repodesk.test.eval;

import static lombok.AccessLevel.PRIVATE;

import com.agentlab.platform.test.postgres.SharedPostgres;
import com.agentlab.repodesk.RepodeskApplication;
import com.agentlab.repodesk.test.github.StandInGitHub;
import com.agentlab.repodesk.test.slack.StandInSlack;

import lombok.NoArgsConstructor;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.function.Function;
import java.util.stream.Stream;

import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.context.support.GenericApplicationContext;

@NoArgsConstructor(access = PRIVATE)
final class EvalAgent {

  static ConfigurableApplicationContext start(
      StandInSlack slack,
      StandInGitHub gitHub,
      Instant now,
      Class<?> recorder,
      String... settings) {
    var standIns =
        Stream.of(
            "--server.port=0",
            "--management.otlp.metrics.export.enabled=false",
            "--spring.ai.model.chat=anthropic",
            "--repodesk.spending.daily-cap=1000",
            "--repodesk.repository=" + gitHub.repository(),
            "--application.clients.github.url=" + gitHub.url(),
            "--application.clients.github.token=" + StandInGitHub.TOKEN,
            "--application.slack.api-url=" + slack.apiUrl(),
            "--application.slack.app-token=" + StandInSlack.APP_TOKEN,
            "--application.slack.bot-token=" + StandInSlack.BOT_TOKEN);
    return new SpringApplicationBuilder(RepodeskApplication.class, recorder)
        .initializers(context ->
            ((GenericApplicationContext) context)
                .registerBean(
                    "clockOfTheEval",
                    Clock.class,
                    () -> Clock.fixed(now, ZoneOffset.UTC),
                    definition -> definition.setPrimary(true)))
        .run(
            Stream.of(standIns, SharedPostgres.newDatabase().arguments(), Stream.of(settings))
                .flatMap(Function.identity())
                .toArray(String[]::new));
  }
}
