package com.agentlab.repodesk.infrastructure.config;

import com.agentlab.platform.advisor.RunCostAdvisor;
import com.agentlab.platform.run.ModelPrices;
import com.agentlab.repodesk.application.config.RepodeskProperties;
import com.agentlab.repodesk.domain.spending.DailyCap;
import com.agentlab.repodesk.domain.spending.SpendingRepository;

import java.time.Clock;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
public class SpendingConfiguration {

  @Bean
  DailyCap dailyCap(SpendingRepository spending, Clock clock, RepodeskProperties properties) {
    return new DailyCap(spending, clock, properties.spending().dailyCap());
  }

  @Bean
  RunCostAdvisor runCostAdvisor(ModelPrices prices, DailyCap cap) {
    return new RunCostAdvisor(prices, cap::spend);
  }
}
