package com.agentlab.newsdesk.infrastructure.config;

import com.agentlab.newsdesk.application.config.NewsDayProperties;
import com.agentlab.newsdesk.domain.newsday.NewsDayCompleteness;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
class NewsDayConfiguration {

  @Bean
  NewsDayCompleteness newsDayCompleteness(NewsDayProperties properties) {
    return new NewsDayCompleteness(properties.deadline(), properties.maxGapShare());
  }
}
