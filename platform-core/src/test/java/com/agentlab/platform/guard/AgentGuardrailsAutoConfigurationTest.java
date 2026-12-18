package com.agentlab.platform.guard;

import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.platform.advisor.GuardAdvisor;
import com.agentlab.platform.audit.AuditEvent;
import com.agentlab.platform.audit.AuditLog;
import com.agentlab.platform.audit.GuardStage;
import com.agentlab.platform.audit.GuardVerdict;
import com.agentlab.platform.run.RunBudget;
import com.agentlab.platform.run.RunContext;
import com.agentlab.platform.run.RunId;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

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
              passed(run, GuardStage.INPUT, "injection"), passed(run, GuardStage.INPUT, "pii"));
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
              passed(run, GuardStage.OUTPUT, "pii"), passed(run, GuardStage.OUTPUT, "injection"));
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
                  passed(run, GuardStage.INPUT, "injection"),
                  passed(run, GuardStage.INPUT, "pii"),
                  refused(run, GuardStage.INPUT));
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
                  passed(run, GuardStage.OUTPUT, "pii"),
                  passed(run, GuardStage.OUTPUT, "injection"),
                  refused(run, GuardStage.OUTPUT));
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

  private static RunContext run() {
    return RunContext.start(RunId.random(), RunBudget.defaults(), "final_answer");
  }

  private static AuditEvent.GuardDecision passed(RunContext run, GuardStage stage, String guard) {
    return new AuditEvent.GuardDecision(
        run.id().toString(), stage, guard, GuardVerdict.PASSED, null);
  }

  private static AuditEvent.GuardDecision refused(RunContext run, GuardStage stage) {
    return new AuditEvent.GuardDecision(
        run.id().toString(), stage, "forbidden", GuardVerdict.REFUSED, "forbidden word");
  }

  static class RecordingAuditLog implements AuditLog {

    private final List<AuditEvent> events = new ArrayList<>();

    @Override
    public synchronized void record(AuditEvent event) {
      events.add(event);
    }

    synchronized List<AuditEvent> decisions() {
      return events.stream().filter(AuditEvent.GuardDecision.class::isInstance).toList();
    }
  }

  @Configuration(proxyBeanMethods = false)
  static class Audit {

    @Bean
    RecordingAuditLog auditLog() {
      return new RecordingAuditLog();
    }
  }

  @Configuration(proxyBeanMethods = false)
  static class AgentGuard {

    @Bean
    Guard forbiddenGuard() {
      return new Guard() {
        @Override
        public String name() {
          return "forbidden";
        }

        @Override
        public Optional<String> check(String text) {
          return text.contains("forbidden") ? Optional.of("forbidden word") : Optional.empty();
        }
      };
    }
  }

  @Configuration(proxyBeanMethods = false)
  static class OwnGuardrails {

    @Bean
    Guardrails ownGuardrails(RecordingAuditLog audit) {
      return new Guardrails(List.of(), List.of(), Duration.ofSeconds(2), audit);
    }
  }
}
