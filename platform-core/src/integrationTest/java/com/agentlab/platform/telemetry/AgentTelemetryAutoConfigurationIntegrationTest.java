package com.agentlab.platform.telemetry;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.agentlab.platform.audit.AuditLog;
import com.agentlab.platform.audit.Slf4jAuditLog;
import com.agentlab.platform.masking.MaskingMeterFilter;
import com.agentlab.platform.masking.MaskingObservationFilter;

import io.micrometer.core.instrument.MeterRegistry;

import java.util.List;
import java.util.stream.Collectors;

import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.ai.model.tool.ToolCallingManager;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.ApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.core.env.Environment;

class AgentTelemetryAutoConfigurationIntegrationTest {

  private static final List<String> CONTENT_SWITCHES =
      List.of(
          "spring.ai.chat.observations.log-prompt",
          "spring.ai.chat.observations.log-completion",
          "spring.ai.chat.client.observations.log-prompt",
          "spring.ai.chat.client.observations.log-completion",
          "spring.ai.tools.observations.include-content");

  @Nested
  @SpringBootTest
  class MinimalAgent {

    @Autowired private ApplicationContext context;
    @Autowired private Environment environment;
    @Autowired private MeterRegistry meters;

    @Test
    void shouldSampleEveryRunTagByAgentAndCaptureNoContent() {
      // when
      var counter = meters.counter("agentlab.test");
      var content =
          CONTENT_SWITCHES.stream()
              .collect(Collectors.toMap(key -> key, key -> environment.getProperty(key, "")));

      // then
      assertThat(environment.getProperty("management.tracing.sampling.probability", Double.class))
          .isEqualTo(1.0);
      assertThat(counter.getId().getTag("agent")).isEqualTo("test-agent");
      assertThat(content)
          .isEqualTo(
              CONTENT_SWITCHES.stream().collect(Collectors.toMap(key -> key, key -> "false")));
    }

    @Test
    void shouldProvideThePlatformTelemetryBeans() {
      // then
      assertThat(context.getBean(RunTelemetry.class)).isNotNull();
      assertThat(context.getBean(PayloadRecorder.class)).isNotNull();
      assertThat(context.getBean(AuditLog.class)).isInstanceOf(MeteredAuditLog.class);
      assertThat(context.getBean(MaskingObservationFilter.class)).isNotNull();
      assertThat(context.getBean(MaskingMeterFilter.class)).isNotNull();
      assertThat(context.getBean(ToolCallingManager.class))
          .isInstanceOf(MeteredToolCallingManager.class);
    }
  }

  @Nested
  @SpringBootTest
  class AgentWithItsOwnAuditLog {

    @Autowired private AuditLog auditLog;

    @TestConfiguration
    static class OwnAuditLog {
      @Bean
      AuditLog ownAuditLog() {
        return new Slf4jAuditLog();
      }
    }

    @Test
    void shouldUseTheAgentsBeanInsteadOfThePlatforms() {
      // then
      assertThat(auditLog).isExactlyInstanceOf(Slf4jAuditLog.class);
    }
  }

  @Test
  void shouldLetTheAgentsOwnConfigurationOverrideADefault() {
    // when
    try (var context = start("override-agent")) {
      var environment = context.getEnvironment();

      // then
      assertThat(environment.getProperty("management.tracing.sampling.probability", Double.class))
          .isEqualTo(0.5);
      assertThat(environment.getProperty("management.metrics.tags.agent"))
          .isEqualTo("override-agent");
    }
  }

  @Test
  void shouldFailStartupWithoutAnApplicationName() {
    // then
    assertThatThrownBy(() -> start("nameless-agent").close())
        .rootCause()
        .hasMessageContaining("spring.application.name");
  }

  private static org.springframework.context.ConfigurableApplicationContext start(String config) {
    return new SpringApplicationBuilder(TelemetryTestApplication.class)
        .web(WebApplicationType.NONE)
        .run("--spring.config.name=" + config);
  }
}
