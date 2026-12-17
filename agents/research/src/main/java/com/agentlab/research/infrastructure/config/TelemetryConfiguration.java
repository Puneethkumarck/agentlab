package com.agentlab.research.infrastructure.config;

import com.agentlab.platform.run.ModelPrices;
import com.agentlab.platform.telemetry.PayloadRecorder;
import com.agentlab.platform.telemetry.RunTelemetry;
import com.agentlab.platform.telemetry.ToolCallMetrics;

import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.observation.ObservationRegistry;
import io.opentelemetry.api.OpenTelemetry;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
class TelemetryConfiguration {

  static final String AGENT = "research";

  @Bean
  RunTelemetry runTelemetry(
      ObservationRegistry observations, MeterRegistry meters, ModelPrices prices) {
    return new RunTelemetry(AGENT, observations, meters, prices);
  }

  @Bean
  ToolCallMetrics toolCallMetrics(MeterRegistry meters) {
    return new ToolCallMetrics(AGENT, meters);
  }

  @Bean
  PayloadRecorder payloadRecorder(OpenTelemetry openTelemetry) {
    return new PayloadRecorder(openTelemetry);
  }
}
