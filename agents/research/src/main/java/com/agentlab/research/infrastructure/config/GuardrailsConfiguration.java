package com.agentlab.research.infrastructure.config;

import com.agentlab.platform.advisor.GuardAdvisor;
import com.agentlab.platform.audit.AuditLog;
import com.agentlab.platform.audit.Slf4jAuditLog;
import com.agentlab.platform.guard.Guardrails;
import com.agentlab.platform.guard.InjectionMarkerGuard;
import com.agentlab.platform.guard.PiiGuard;
import com.agentlab.platform.masking.MaskingMeterFilter;
import com.agentlab.platform.masking.MaskingObservationFilter;
import com.agentlab.platform.telemetry.MeteredAuditLog;
import com.agentlab.research.application.config.ResearchProperties;

import io.micrometer.core.instrument.MeterRegistry;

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
  AuditLog auditLog(MeterRegistry meters) {
    return new MeteredAuditLog(new Slf4jAuditLog(), TelemetryConfiguration.AGENT, meters);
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

  @Bean
  MaskingObservationFilter maskingObservationFilter() {
    return new MaskingObservationFilter();
  }

  @Bean
  MaskingMeterFilter maskingMeterFilter() {
    return new MaskingMeterFilter();
  }
}
