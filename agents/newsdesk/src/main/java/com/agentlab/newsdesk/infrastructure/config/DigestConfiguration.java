package com.agentlab.newsdesk.infrastructure.config;

import com.agentlab.newsdesk.infrastructure.engine.StageOptionsFactory;
import com.agentlab.platform.advisor.GuardAdvisor;
import com.agentlab.platform.advisor.ModelFallbackAdvisor;
import com.agentlab.platform.prompt.PromptRegistry;
import com.agentlab.platform.stage.StageCaller;

import java.time.Clock;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
class DigestConfiguration {

  @Bean
  Clock clock() {
    return Clock.systemUTC();
  }

  @Bean
  PromptRegistry promptRegistry() {
    return new PromptRegistry();
  }

  @Bean
  StageCaller stageCaller(
      ChatClient.Builder client,
      ModelFallbackAdvisor fallback,
      GuardAdvisor guard,
      StageOptionsFactory options) {
    return new StageCaller(client, fallback, guard, options.forStages());
  }
}
