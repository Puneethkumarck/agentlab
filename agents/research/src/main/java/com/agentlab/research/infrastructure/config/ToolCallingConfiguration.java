package com.agentlab.research.infrastructure.config;

import com.agentlab.platform.guard.FencingToolCallingManager;
import com.agentlab.research.domain.report.ReportValidator;
import com.agentlab.research.infrastructure.engine.RepairingToolCallingManager;

import org.springframework.ai.model.tool.ToolCallingManager;
import org.springframework.beans.factory.config.BeanPostProcessor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
public class ToolCallingConfiguration {

  @Bean
  static BeanPostProcessor repairingToolCallingManager() {
    return new BeanPostProcessor() {
      @Override
      public Object postProcessAfterInitialization(Object bean, String beanName) {
        return bean instanceof ToolCallingManager manager
                && !(bean instanceof FencingToolCallingManager)
            ? new FencingToolCallingManager(
                new RepairingToolCallingManager(manager, new ReportValidator()))
            : bean;
      }
    };
  }
}
