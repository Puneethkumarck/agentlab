package com.agentlab.platform;

import static lombok.AccessLevel.PRIVATE;
import static org.assertj.core.api.Assertions.assertThat;

import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import lombok.NoArgsConstructor;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.util.Map;

import org.springframework.boot.WebApplicationType;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.core.env.MapPropertySource;
import org.springframework.core.env.StandardEnvironment;

@NoArgsConstructor(access = PRIVATE)
public final class CommonFixtures {

  private static final JsonMapper JSON = JsonMapper.builder().build();

  public static StandardEnvironment agentEnvironment(Map<String, Object> settings) {
    var environment = new StandardEnvironment();
    environment.getPropertySources().addLast(new MapPropertySource("agent", Map.copyOf(settings)));
    environment
        .getPropertySources()
        .remove(StandardEnvironment.SYSTEM_ENVIRONMENT_PROPERTY_SOURCE_NAME);
    return environment;
  }

  public static ConfigurableApplicationContext start(
      Class<?> application, String config, String... args) {
    var arguments = new String[args.length + 1];
    arguments[0] = "--spring.config.name=" + config;
    System.arraycopy(args, 0, arguments, 1, args.length);
    return new SpringApplicationBuilder(application).web(WebApplicationType.NONE).run(arguments);
  }

  public static JsonNode onlyJson(ListAppender<ILoggingEvent> appender) {
    assertThat(appender.list).hasSize(1);
    return JSON.readTree(appender.list.getFirst().getFormattedMessage());
  }
}
