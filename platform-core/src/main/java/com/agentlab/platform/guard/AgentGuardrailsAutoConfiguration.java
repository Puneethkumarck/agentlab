package com.agentlab.platform.guard;

import com.agentlab.platform.advisor.GuardAdvisor;
import com.agentlab.platform.audit.AuditLog;
import com.agentlab.platform.telemetry.AgentTelemetryAutoConfiguration;

import java.util.ArrayList;
import java.util.List;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;

@AutoConfiguration(after = AgentTelemetryAutoConfiguration.class)
@EnableConfigurationProperties(AgentGuardProperties.class)
public class AgentGuardrailsAutoConfiguration {

  @Bean
  @ConditionalOnMissingBean
  InjectionMarkerGuard injectionMarkerGuard() {
    return new InjectionMarkerGuard();
  }

  @Bean
  @ConditionalOnMissingBean
  PiiGuard piiGuard() {
    return new PiiGuard();
  }

  @Bean
  @ConditionalOnMissingBean
  Guardrails guardrails(
      InjectionMarkerGuard injection,
      PiiGuard pii,
      ObjectProvider<Guard> guards,
      AuditLog audit,
      AgentGuardProperties properties) {
    var extra = guards.orderedStream().filter(guard -> guard != injection && guard != pii).toList();
    return new Guardrails(
        withExtra(
            List.of(injection, pii),
            extra.stream().filter(guard -> !(guard instanceof OutputGuard)).toList()),
        withExtra(List.of(pii, injection), extra),
        properties.timeout(),
        audit);
  }

  @Bean
  @ConditionalOnMissingBean
  GuardAdvisor guardAdvisor(Guardrails guardrails) {
    return new GuardAdvisor(guardrails);
  }

  private static List<Guard> withExtra(List<Guard> defaults, List<Guard> extra) {
    var all = new ArrayList<>(defaults);
    all.addAll(extra);
    return all;
  }
}
