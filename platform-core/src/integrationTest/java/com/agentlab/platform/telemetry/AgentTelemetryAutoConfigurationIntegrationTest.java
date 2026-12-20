package com.agentlab.platform.telemetry;

import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.platform.audit.AuditLog;
import com.agentlab.platform.audit.Slf4jAuditLog;
import com.agentlab.platform.masking.MaskingMeterFilter;
import com.agentlab.platform.masking.MaskingObservationFilter;
import com.agentlab.platform.run.ModelPrices;

import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.observation.ObservationRegistry;
import io.opentelemetry.api.OpenTelemetry;

import java.util.List;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.ai.model.tool.ToolCallingManager;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.ApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.core.annotation.Order;
import org.springframework.core.env.Environment;

class AgentTelemetryAutoConfigurationIntegrationTest extends TelemetryIntegrationTest {

  private static final List<String> CONTENT_SWITCHES =
      List.of(
          "spring.ai.chat.observations.log-prompt",
          "spring.ai.chat.observations.log-completion",
          "spring.ai.chat.client.observations.log-prompt",
          "spring.ai.chat.client.observations.log-completion",
          "spring.ai.tools.observations.include-content");

  @Autowired private ApplicationContext context;
  @Autowired private Environment environment;
  @Autowired private MeterRegistry meters;

  @Test
  void shouldKeepEveryRun() {
    // when
    var sampling = environment.getProperty("management.tracing.sampling.probability", Double.class);

    // then
    assertThat(sampling).isEqualTo(1.0);
  }

  @Test
  void shouldTagEveryMeterWithTheAgentsName() {
    // when
    var counter = meters.counter("agentlab.test");

    // then
    assertThat(counter.getId().getTag("agent")).isEqualTo("test-agent");
  }

  @Test
  void shouldShowTheObjectiveForSuccess() {
    // when
    var success = meters.get("agentlab.objective.success").gauge().value();

    // then
    assertThat(success).isEqualTo(0.95);
  }

  @Test
  void shouldShowTheObjectiveForTime() {
    // when
    var p95 = meters.get("agentlab.objective.p95").timeGauge().value(TimeUnit.SECONDS);

    // then
    assertThat(p95).isEqualTo(60);
  }

  @Test
  void shouldNeverCapturePromptsCompletionsOrToolContent() {
    // when
    var settings =
        CONTENT_SWITCHES.stream()
            .collect(Collectors.toMap(key -> key, key -> environment.getProperty(key, "")));

    // then
    assertThat(settings)
        .isEqualTo(CONTENT_SWITCHES.stream().collect(Collectors.toMap(key -> key, key -> "false")));
  }

  @Test
  void shouldProvideOneOfEachPlatformTelemetryBean() {
    // when
    var beans =
        List.of(
                RunTelemetry.class,
                PayloadRecorder.class,
                AuditLog.class,
                MaskingObservationFilter.class,
                MaskingMeterFilter.class)
            .stream()
            .collect(Collectors.toMap(type -> type, type -> context.getBeansOfType(type).size()));

    // then
    assertThat(beans).allSatisfy((type, count) -> assertThat(count).as(type.getName()).isOne());
    assertThat(context.getBean(AuditLog.class)).isInstanceOf(MeteredAuditLog.class);
    assertThat(context.getBean(ToolCallingManager.class))
        .isInstanceOf(MeteredToolCallingManager.class);
  }

  @Nested
  @Import(WhenAgentDefinesItsOwnBeans.OwnBeans.class)
  class WhenAgentDefinesItsOwnBeans {

    @Autowired private ApplicationContext context;

    @TestConfiguration
    static class OwnBeans {
      @Bean
      AuditLog ownAuditLog() {
        return new Slf4jAuditLog();
      }

      @Bean
      RunTelemetry ownRunTelemetry(
          ObservationRegistry observations, MeterRegistry meters, ModelPrices prices) {
        return new RunTelemetry("own", observations, meters, prices);
      }

      @Bean
      PayloadRecorder ownPayloadRecorder(OpenTelemetry openTelemetry) {
        return new PayloadRecorder(openTelemetry);
      }

      @Bean
      MaskingObservationFilter ownMaskingObservationFilter() {
        return new MaskingObservationFilter();
      }

      @Bean
      MaskingMeterFilter ownMaskingMeterFilter() {
        return new MaskingMeterFilter();
      }
    }

    @Test
    void shouldUseTheAgentsBeansInsteadOfThePlatforms() {
      // when
      var names =
          List.of(
                  AuditLog.class,
                  RunTelemetry.class,
                  PayloadRecorder.class,
                  MaskingObservationFilter.class,
                  MaskingMeterFilter.class)
              .stream()
              .flatMap(type -> context.getBeansOfType(type).keySet().stream())
              .collect(Collectors.toSet());

      // then
      assertThat(names)
          .isEqualTo(
              Set.of(
                  "ownAuditLog",
                  "ownRunTelemetry",
                  "ownPayloadRecorder",
                  "ownMaskingObservationFilter",
                  "ownMaskingMeterFilter"));
    }
  }

  @Nested
  @Import(WhenAgentAddsToolCallingDecorators.Decorators.class)
  class WhenAgentAddsToolCallingDecorators {

    private static final List<String> APPLIED = new CopyOnWriteArrayList<>();

    @Autowired private ToolCallingManager manager;

    @TestConfiguration
    static class Decorators {
      @Bean
      @Order(2)
      ToolCallingManagerDecorator outerDecorator() {
        return manager -> {
          APPLIED.add("outer");
          return manager;
        };
      }

      @Bean
      @Order(1)
      ToolCallingManagerDecorator innerDecorator() {
        return manager -> {
          APPLIED.add("inner");
          return manager;
        };
      }
    }

    @Test
    void shouldApplyThemInOrderInsideTheMetering() {
      // when
      var applied = List.copyOf(APPLIED);

      // then
      assertThat(applied).containsExactly("inner", "outer");
      assertThat(manager).isInstanceOf(MeteredToolCallingManager.class);
    }
  }
}
