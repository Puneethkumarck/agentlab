package com.agentlab.coach.test.config;

import com.agentlab.coach.CoachApplication;
import com.agentlab.coach.api.model.SessionResponse;
import com.agentlab.platform.eval.test.support.EvalRecorderConfiguration;
import com.agentlab.platform.test.postgres.SharedPostgres;
import com.agentlab.platform.test.postgres.TestDatabase;

import java.nio.file.Path;
import java.util.function.Function;
import java.util.stream.Stream;

import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.web.server.context.WebServerApplicationContext;
import org.springframework.context.ConfigurableApplicationContext;

public record StartedCoach(ConfigurableApplicationContext context) implements AutoCloseable {

  public static StartedCoach start(TestDatabase database) {
    var arguments =
        Stream.concat(Stream.of(TestProperties.arguments(database)), Stream.of("--server.port=0"))
            .toArray(String[]::new);
    return new StartedCoach(
        new SpringApplicationBuilder(CoachApplication.class).profiles("test").run(arguments));
  }

  public static StartedCoach measured(Path course, String... settings) {
    var own =
        Stream.of(
            "--server.port=0",
            "--management.otlp.metrics.export.enabled=false",
            "--spring.ai.model.chat=anthropic",
            "--coach.course.file=" + course);
    return new StartedCoach(
        new SpringApplicationBuilder(
                CoachApplication.class,
                EvalRecorderConfiguration.class,
                MovableClockConfiguration.class)
            .run(
                Stream.of(own, SharedPostgres.newDatabase().arguments(), Stream.of(settings))
                    .flatMap(Function.identity())
                    .toArray(String[]::new)));
  }

  public static SessionResponse firstTurn(TestDatabase database, String learner, String message) {
    try (var coach = start(database)) {
      var session = coach.client().open(learner);
      coach.client().send(session, message);
      return session;
    }
  }

  public CoachClient client() {
    var server = ((WebServerApplicationContext) context).getWebServer();
    return new CoachClient(server.getPort());
  }

  @Override
  public void close() {
    context.close();
  }
}
