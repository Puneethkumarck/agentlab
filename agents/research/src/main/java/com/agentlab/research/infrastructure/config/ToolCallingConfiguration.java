package com.agentlab.research.infrastructure.config;

import com.agentlab.platform.telemetry.ToolCallingManagerDecorator;
import com.agentlab.research.domain.report.ReportValidator;
import com.agentlab.research.infrastructure.engine.RepairingToolCallingManager;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
public class ToolCallingConfiguration {

  @Bean
  ToolCallingManagerDecorator repairingToolCallingManager() {
    return manager -> new RepairingToolCallingManager(manager, new ReportValidator());
  }
}
