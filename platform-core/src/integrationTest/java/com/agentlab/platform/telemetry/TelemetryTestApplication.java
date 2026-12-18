package com.agentlab.platform.telemetry;

import com.agentlab.platform.run.ModelPrices;

import java.util.Map;

import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

@SpringBootApplication
class TelemetryTestApplication {

  @Bean
  ModelPrices modelPrices() {
    return new ModelPrices(Map.of());
  }
}
