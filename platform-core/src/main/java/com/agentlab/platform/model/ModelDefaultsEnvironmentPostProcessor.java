package com.agentlab.platform.model;

import com.agentlab.platform.telemetry.PlatformDefaults;

import org.springframework.boot.EnvironmentPostProcessor;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.context.config.ConfigDataEnvironmentPostProcessor;
import org.springframework.core.Ordered;
import org.springframework.core.env.ConfigurableEnvironment;

public class ModelDefaultsEnvironmentPostProcessor implements EnvironmentPostProcessor, Ordered {

  static final String SOURCE = "agentlabModelDefaults";
  private static final String LOCATION = "com/agentlab/platform/model/model-defaults.yml";

  @Override
  public void postProcessEnvironment(
      ConfigurableEnvironment environment, SpringApplication application) {
    PlatformDefaults.addLast(environment, SOURCE, LOCATION);
  }

  @Override
  public int getOrder() {
    return ConfigDataEnvironmentPostProcessor.ORDER + 1;
  }
}
