package com.agentlab.research.infrastructure.config;

import com.agentlab.research.application.config.ResearchProperties;
import com.agentlab.research.domain.research.ResearchEngine;
import com.agentlab.research.infrastructure.engine.FrameworkLoopResearchAdapter;
import com.agentlab.research.infrastructure.engine.HandWrittenLoopResearchAdapter;

import lombok.extern.slf4j.Slf4j;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;

@Slf4j
@Configuration(proxyBeanMethods = false)
public class ResearchEngineConfiguration {

  @Bean
  @Primary
  ResearchEngine researchEngine(
      ResearchProperties properties,
      FrameworkLoopResearchAdapter framework,
      HandWrittenLoopResearchAdapter handWritten) {
    log.info("research engine: {} loop", properties.loop());
    return switch (properties.loop()) {
      case FRAMEWORK -> framework;
      case HAND_WRITTEN -> handWritten;
    };
  }
}
