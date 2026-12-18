package com.agentlab.platform.telemetry;

import com.agentlab.platform.audit.AuditLog;
import com.agentlab.platform.audit.Slf4jAuditLog;
import com.agentlab.platform.masking.MaskingMeterFilter;
import com.agentlab.platform.masking.MaskingObservationFilter;
import com.agentlab.platform.run.ModelPrices;

import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.observation.ObservationRegistry;
import io.opentelemetry.api.OpenTelemetry;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.core.env.Environment;

/**
 * The observability every agent shares (AG-H4): run telemetry, payload records, the metered audit
 * log, masking of observations and meter tags, and the tool-calling chain. The agent's name is its
 * {@code spring.application.name}. Each bean backs off when the agent defines its own.
 */
@AutoConfiguration(
    afterName = {
      "org.springframework.boot.opentelemetry.autoconfigure.OpenTelemetrySdkAutoConfiguration",
      "org.springframework.boot.micrometer.observation.autoconfigure.ObservationAutoConfiguration",
      "org.springframework.boot.micrometer.metrics.autoconfigure.MetricsAutoConfiguration",
      "org.springframework.boot.micrometer.metrics.autoconfigure.CompositeMeterRegistryAutoConfiguration"
    })
public class AgentTelemetryAutoConfiguration {

  static final String NAME = "spring.application.name";

  static String agentName(Environment environment) {
    var name = environment.getProperty(NAME);
    if (name == null || name.isBlank()) {
      throw new IllegalStateException(
          "Set " + NAME + ": the platform tags every metric and log with the agent's name");
    }
    return name;
  }

  @Bean
  static ToolCallingChainPostProcessor toolCallingChainPostProcessor(
      Environment environment,
      ObjectProvider<MeterRegistry> meters,
      ObjectProvider<ToolCallingManagerDecorator> decorators) {
    return new ToolCallingChainPostProcessor(
        agentName(environment), meters::getObject, () -> decorators.orderedStream().toList());
  }

  @Bean
  @ConditionalOnMissingBean
  MaskingObservationFilter maskingObservationFilter() {
    return new MaskingObservationFilter();
  }

  @Bean
  @ConditionalOnMissingBean
  MaskingMeterFilter maskingMeterFilter() {
    return new MaskingMeterFilter();
  }

  @Bean
  @ConditionalOnMissingBean
  @ConditionalOnBean({ModelPrices.class, ObservationRegistry.class, MeterRegistry.class})
  RunTelemetry runTelemetry(
      Environment environment,
      ObservationRegistry observations,
      MeterRegistry meters,
      ModelPrices prices) {
    return new RunTelemetry(agentName(environment), observations, meters, prices);
  }

  @Bean
  @ConditionalOnMissingBean
  @ConditionalOnBean(OpenTelemetry.class)
  PayloadRecorder payloadRecorder(OpenTelemetry openTelemetry) {
    return new PayloadRecorder(openTelemetry);
  }

  @Bean
  @ConditionalOnMissingBean
  @ConditionalOnBean(MeterRegistry.class)
  AuditLog auditLog(Environment environment, MeterRegistry meters) {
    return new MeteredAuditLog(new Slf4jAuditLog(), agentName(environment), meters);
  }
}
