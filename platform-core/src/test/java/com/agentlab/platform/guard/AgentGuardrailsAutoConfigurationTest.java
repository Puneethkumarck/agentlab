package com.agentlab.platform.guard;

import static com.agentlab.platform.guard.GuardFixtures.decision;
import static com.agentlab.platform.guard.GuardFixtures.outputGuard;
import static com.agentlab.platform.run.RunFixtures.run;
import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.platform.advisor.GuardAdvisor;
import com.agentlab.platform.audit.GuardStage;
import com.agentlab.platform.audit.GuardVerdict;
import com.agentlab.platform.guard.GuardFixtures.ForbiddenGuard;
import com.agentlab.platform.guard.GuardFixtures.RecordingAuditLog;

import java.time.Duration;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.annotation.Bean;

class AgentGuardrailsAutoConfigurationTest {

  private static final String CLEAN = "What is the capital of Australia?";

  private final ApplicationContextRunner runner =
      new ApplicationContextRunner()
          .withConfiguration(AutoConfigurations.of(AgentGuardrailsAutoConfiguration.class))
          .withUserConfiguration(Audit.class);

  @Test
  void shouldCheckInputWithInjectionThenPii() {
    runner.run(context -> {
      // given
      var run = run();

      // when
      context.getBean(Guardrails.class).checkInput(run, CLEAN);

      // then
      assertThat(context.getBean(RecordingAuditLog.class).decisions())
          .containsExactly(
              decision(
                  run.id().toString(), GuardStage.INPUT, "injection", GuardVerdict.PASSED, null),
              decision(run.id().toString(), GuardStage.INPUT, "pii", GuardVerdict.PASSED, null));
      assertThat(context.getBean(AgentGuardProperties.class).timeout())
          .isEqualTo(Duration.ofSeconds(1));
      assertThat(context).hasSingleBean(GuardAdvisor.class);
    });
  }

  @Test
  void shouldCheckOutputWithPiiThenInjection() {
    runner.run(context -> {
      // given
      var run = run();

      // when
      context.getBean(Guardrails.class).checkOutput(run, CLEAN);

      // then
      assertThat(context.getBean(RecordingAuditLog.class).decisions())
          .containsExactly(
              decision(run.id().toString(), GuardStage.OUTPUT, "pii", GuardVerdict.PASSED, null),
              decision(
                  run.id().toString(), GuardStage.OUTPUT, "injection", GuardVerdict.PASSED, null));
    });
  }

  @Test
  void shouldRunAnAgentGuardAfterTheDefaultsAtInput() {
    runner
        .withUserConfiguration(AgentGuard.class)
        .run(context -> {
          // given
          var run = run();

          // when
          var passed = context.getBean(Guardrails.class).checkInput(run, "forbidden word");

          // then
          assertThat(passed).isFalse();
          assertThat(context.getBean(RecordingAuditLog.class).decisions())
              .containsExactly(
                  decision(
                      run.id().toString(),
                      GuardStage.INPUT,
                      "injection",
                      GuardVerdict.PASSED,
                      null),
                  decision(run.id().toString(), GuardStage.INPUT, "pii", GuardVerdict.PASSED, null),
                  decision(
                      run.id().toString(),
                      GuardStage.INPUT,
                      "forbidden",
                      GuardVerdict.REFUSED,
                      "forbidden word"));
        });
  }

  @Test
  void shouldRunAnAgentGuardAfterTheDefaultsAtOutput() {
    runner
        .withUserConfiguration(AgentGuard.class)
        .run(context -> {
          // given
          var run = run();

          // when
          var passed = context.getBean(Guardrails.class).checkOutput(run, "forbidden word");

          // then
          assertThat(passed).isFalse();
          assertThat(context.getBean(RecordingAuditLog.class).decisions())
              .containsExactly(
                  decision(
                      run.id().toString(), GuardStage.OUTPUT, "pii", GuardVerdict.PASSED, null),
                  decision(
                      run.id().toString(),
                      GuardStage.OUTPUT,
                      "injection",
                      GuardVerdict.PASSED,
                      null),
                  decision(
                      run.id().toString(),
                      GuardStage.OUTPUT,
                      "forbidden",
                      GuardVerdict.REFUSED,
                      "forbidden word"));
        });
  }

  @Test
  void shouldUseTheAgentsOwnGuardrails() {
    // when
    runner
        .withUserConfiguration(OwnGuardrails.class)
        .run(context -> {
          // then
          assertThat(context).hasSingleBean(Guardrails.class);
          assertThat(context.getBean(Guardrails.class)).isSameAs(context.getBean("ownGuardrails"));
          assertThat(context.getBean(GuardAdvisor.class))
              .extracting("guardrails")
              .isSameAs(context.getBean("ownGuardrails"));
        });
  }

  @ParameterizedTest
  @CsvSource({"0s, PT0S", "-1s, PT-1S"})
  void shouldFailStartupWhenTheTimeoutIsNotPositive(String timeout, String shown) {
    // when
    runner
        .withPropertyValues("agentlab.guard.timeout=" + timeout)
        .run(context -> {
          // then
          assertThat(context).hasFailed();
          assertThat(context.getStartupFailure())
              .rootCause()
              .hasMessage("agentlab.guard.timeout must be positive: " + shown);
        });
  }

  @TestConfiguration(proxyBeanMethods = false)
  static class Audit {

    @Bean
    RecordingAuditLog auditLog() {
      return new RecordingAuditLog();
    }
  }

  @TestConfiguration(proxyBeanMethods = false)
  static class AgentGuard {

    @Bean
    Guard forbiddenGuard() {
      return new ForbiddenGuard();
    }
  }

  @TestConfiguration(proxyBeanMethods = false)
  static class OwnGuardrails {

    @Bean
    Guardrails ownGuardrails(RecordingAuditLog audit) {
      return new Guardrails(List.of(), List.of(), Duration.ofSeconds(2), audit);
    }
  }

  @Test
  void shouldNotCheckInputWithAnOutputGuard() {
    runner
        .withBean("outputOnly", OutputGuard.class, () -> outputGuard("forbidden"))
        .run(context -> {
          // given
          var guardrails = context.getBean(Guardrails.class);

          // when
          var passed =
              List.of(
                  guardrails.checkInput(run(), "forbidden word"),
                  guardrails.checkOutput(run(), "forbidden word"));

          // then
          assertThat(passed).containsExactly(true, false);
        });
  }
}
