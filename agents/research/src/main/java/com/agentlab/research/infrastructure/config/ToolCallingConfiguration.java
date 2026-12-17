package com.agentlab.research.infrastructure.config;

import com.agentlab.platform.guard.FencingToolCallingManager;
import com.agentlab.platform.telemetry.MeteredToolCallingManager;
import com.agentlab.research.domain.report.ReportValidator;
import com.agentlab.research.infrastructure.engine.RepairingToolCallingManager;

import io.micrometer.core.instrument.MeterRegistry;

import org.springframework.ai.model.tool.ToolCallingManager;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.config.BeanPostProcessor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
public class ToolCallingConfiguration {

  @Bean
  static BeanPostProcessor repairingToolCallingManager(ObjectProvider<MeterRegistry> meters) {
    return new BeanPostProcessor() {
      @Override
      public Object postProcessAfterInitialization(Object bean, String beanName) {
        return bean instanceof ToolCallingManager manager
                && !(bean instanceof MeteredToolCallingManager)
            ? new MeteredToolCallingManager(
                new FencingToolCallingManager(
                    new RepairingToolCallingManager(manager, new ReportValidator())),
                TelemetryConfiguration.AGENT,
                meters.getObject())
            : bean;
      }
    };
  }
}
