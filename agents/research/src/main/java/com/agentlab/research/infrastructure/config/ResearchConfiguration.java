package com.agentlab.research.infrastructure.config;

import com.agentlab.platform.advisor.ModelFallbackAdvisor;
import com.agentlab.platform.prompt.PromptRegistry;

import java.time.Clock;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
public class ResearchConfiguration {

  @Bean
  Clock clock() {
    return Clock.systemUTC();
  }

  @Bean
  PromptRegistry promptRegistry() {
    return new PromptRegistry();
  }

  @Bean
  ChatClient researchChatClient(ChatClient.Builder builder, ModelFallbackAdvisor fallback) {
    return builder.defaultAdvisors(fallback).build();
  }
}
