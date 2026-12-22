package com.agentlab.coach.test.config;

import com.agentlab.coach.CoachApplication;
import com.agentlab.platform.test.postgres.TestDatabase;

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

  public CoachClient client() {
    var server = ((WebServerApplicationContext) context).getWebServer();
    return new CoachClient(server.getPort());
  }

  @Override
  public void close() {
    context.close();
  }
}
