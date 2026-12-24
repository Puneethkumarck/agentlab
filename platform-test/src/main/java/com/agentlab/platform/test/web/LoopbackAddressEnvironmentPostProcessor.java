package com.agentlab.platform.test.web;

import java.util.Map;

import org.springframework.boot.EnvironmentPostProcessor;
import org.springframework.boot.SpringApplication;
import org.springframework.core.env.ConfigurableEnvironment;
import org.springframework.core.env.MapPropertySource;

public class LoopbackAddressEnvironmentPostProcessor implements EnvironmentPostProcessor {

  static final String ADDRESS = "server.address";
  static final String LOOPBACK = "127.0.0.1";
  private static final String SOURCE = "agentlabTestAddress";

  @Override
  public void postProcessEnvironment(
      ConfigurableEnvironment environment, SpringApplication application) {
    environment
        .getPropertySources()
        .addLast(new MapPropertySource(SOURCE, Map.of(ADDRESS, LOOPBACK)));
  }
}
