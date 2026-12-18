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
  void shouldCheckInputThenOutputInTheDefaultOrder() {
    // when
    runner.run(context -> {
      var run = run();
      context.getBean(Guardrails.class).checkInput(run, CLEAN);
      context.getBean(Guardrails.class).checkOutput(run, CLEAN);

      // then
      assertThat(context.getBean(RecordingAuditLog.class).decisions())
          .containsExactly(
              passed(run, GuardStage.INPUT, "injection"),
              passed(run, GuardStage.INPUT, "pii"),
              passed(run, GuardStage.OUTPUT, "pii"),
              passed(run, GuardStage.OUTPUT, "injection"));
      assertThat(context.getBean(AgentGuardProperties.class).timeout())
          .isEqualTo(Duration.ofSeconds(1));
      assertThat(context).hasSingleBean(GuardAdvisor.class);
    });
  }

  @Test
  void shouldRunAnAgentGuardAfterTheDefaultsAtBothStages() {
    // when
    runner
        .withUserConfiguration(AgentGuard.class)
        .run(context -> {
          var inputRun = run();
          var outputRun = run();
          var input = context.getBean(Guardrails.class).checkInput(inputRun, "forbidden word");
          var output = context.getBean(Guardrails.class).checkOutput(outputRun, "forbidden word");

          // then
          var audit = context.getBean(RecordingAuditLog.class);
          assertThat(input).isFalse();
          assertThat(output).isFalse();
          assertThat(audit.decisions(inputRun))
              .containsExactly(
                  passed(inputRun, GuardStage.INPUT, "injection"),
                  passed(inputRun, GuardStage.INPUT, "pii"),
                  refused(inputRun, GuardStage.INPUT));
          assertThat(audit.decisions(outputRun))
              .containsExactly(
                  passed(outputRun, GuardStage.OUTPUT, "pii"),
                  passed(outputRun, GuardStage.OUTPUT, "injection"),
                  refused(outputRun, GuardStage.OUTPUT));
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
          assertThat(context).hasSingleBean(GuardAdvisor.class);
        });
  }

  @Test
  void shouldFailStartupWhenTheTimeoutIsNotPositive() {
    // when
    runner
        .withPropertyValues("agentlab.guard.timeout=0s")
        .run(context -> {
          // then
          assertThat(context).hasFailed();
          assertThat(context.getStartupFailure())
              .rootCause()
              .hasMessage("agentlab.guard.timeout must be positive: PT0S");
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

    synchronized List<AuditEvent> decisions(RunContext run) {
      return decisions().stream()
          .filter(event -> ((AuditEvent.GuardDecision) event).runId().equals(run.id().toString()))
          .toList();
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
