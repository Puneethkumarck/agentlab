package com.agentlab.platform;

import static lombok.AccessLevel.PRIVATE;

import lombok.NoArgsConstructor;

import java.util.Map;

import org.springframework.boot.WebApplicationType;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.core.env.MapPropertySource;
import org.springframework.core.env.StandardEnvironment;

@NoArgsConstructor(access = PRIVATE)
public final class CommonFixtures {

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
}
