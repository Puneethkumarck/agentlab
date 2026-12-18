package com.agentlab.platform.telemetry;

import com.agentlab.platform.run.ModelPrices;

import java.util.Map;

import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

/** The smallest agent: a name, model prices and the platform on its classpath. */
@SpringBootApplication
class TelemetryTestApplication {

  @Bean
  ModelPrices modelPrices() {
    return new ModelPrices(Map.of());
  }
}
