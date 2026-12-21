package com.agentlab.platform.telemetry;

import com.agentlab.platform.audit.AuditLog;
import com.agentlab.platform.audit.Slf4jAuditLog;
import com.agentlab.platform.masking.MaskingMeterFilter;
import com.agentlab.platform.masking.MaskingObservationFilter;
import com.agentlab.platform.model.AgentModelAutoConfiguration;
import com.agentlab.platform.run.ModelPrices;

import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.observation.ObservationRegistry;
import io.opentelemetry.api.OpenTelemetry;

import java.util.Map;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBooleanProperty;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import org.springframework.http.server.observation.ServerRequestObservationContext;

@AutoConfiguration(
    after = AgentModelAutoConfiguration.class,
    afterName = {
      "org.springframework.boot.opentelemetry.autoconfigure.OpenTelemetrySdkAutoConfiguration",
      "org.springframework.boot.micrometer.observation.autoconfigure.ObservationAutoConfiguration",
      "org.springframework.boot.micrometer.metrics.autoconfigure.MetricsAutoConfiguration",
      "org.springframework.boot.micrometer.metrics.autoconfigure.CompositeMeterRegistryAutoConfiguration"
    })
@EnableConfigurationProperties(AgentObjectiveProperties.class)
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
  StageObservationFilter stageObservationFilter(ObjectProvider<ModelPrices> prices) {
    return new StageObservationFilter(prices.getIfAvailable(() -> new ModelPrices(Map.of())));
  }

  @Bean
  @ConditionalOnMissingBean
  UnknownToolObservationFilter unknownToolObservationFilter() {
    return new UnknownToolObservationFilter();
  }

  @Bean
  @ConditionalOnMissingBean
  ObjectiveMeters objectiveMeters(AgentObjectiveProperties objective) {
    return new ObjectiveMeters(objective);
  }

  @Bean
  @ConditionalOnMissingBean
  MaskingMeterFilter maskingMeterFilter() {
    return new MaskingMeterFilter();
  }

  @Bean
  @ConditionalOnMissingBean
  @ConditionalOnBean(ModelPrices.class)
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
  AuditLog auditLog(Environment environment, MeterRegistry meters) {
    return new MeteredAuditLog(new Slf4jAuditLog(), agentName(environment), meters);
  }

  @Configuration(proxyBeanMethods = false)
  @ConditionalOnClass(ServerRequestObservationContext.class)
  @ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.SERVLET)
  static class WebRequests {

    @Bean
    @ConditionalOnMissingBean
    @ConditionalOnBooleanProperty(
        name = "agentlab.telemetry.health-checks",
        havingValue = false,
        matchIfMissing = true)
    HealthCheckObservationPredicate healthCheckObservationPredicate(
        @Value("${management.endpoints.web.base-path:/actuator}") String actuatorPath) {
      return new HealthCheckObservationPredicate(actuatorPath);
    }
  }
}
