package com.agentlab.research.infrastructure.config;

import com.agentlab.platform.advisor.GuardAdvisor;
import com.agentlab.platform.audit.AuditLog;
import com.agentlab.platform.guard.Guardrails;
import com.agentlab.platform.guard.InjectionMarkerGuard;
import com.agentlab.platform.guard.PiiGuard;
import com.agentlab.research.application.config.ResearchProperties;

import java.util.List;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
public class GuardrailsConfiguration {

  @Bean
  InjectionMarkerGuard injectionMarkerGuard() {
    return new InjectionMarkerGuard();
  }

  @Bean
  PiiGuard piiGuard() {
    return new PiiGuard();
  }

  @Bean
  Guardrails guardrails(
      InjectionMarkerGuard injection, PiiGuard pii, AuditLog audit, ResearchProperties properties) {
    return new Guardrails(
        List.of(injection, pii), List.of(pii, injection), properties.guard().timeout(), audit);
  }

  @Bean
  GuardAdvisor guardAdvisor(Guardrails guardrails) {
    return new GuardAdvisor(guardrails);
  }
}
