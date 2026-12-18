package com.agentlab.platform.telemetry;

import static lombok.AccessLevel.PRIVATE;

import lombok.NoArgsConstructor;

import java.io.IOException;
import java.io.UncheckedIOException;

import org.springframework.boot.env.YamlPropertySourceLoader;
import org.springframework.core.env.ConfigurableEnvironment;
import org.springframework.core.io.ClassPathResource;

@NoArgsConstructor(access = PRIVATE)
public final class PlatformDefaults {

  public static void addLast(ConfigurableEnvironment environment, String source, String location) {
    try {
      new YamlPropertySourceLoader()
          .load(source, new ClassPathResource(location, PlatformDefaults.class.getClassLoader()))
          .forEach(loaded -> environment.getPropertySources().addLast(loaded));
    } catch (IOException e) {
      throw new UncheckedIOException("Cannot read " + location, e);
    }
  }
}
