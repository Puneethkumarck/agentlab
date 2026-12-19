package com.agentlab.platform.stage;

import com.agentlab.platform.advisor.GuardAdvisor;
import com.agentlab.platform.advisor.ModelFallbackAdvisor;
import com.agentlab.platform.model.AgentModelProperties;

import com.anthropic.models.messages.OutputConfig;

import org.springframework.ai.anthropic.AnthropicChatOptions;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

@SpringBootApplication
class StageTestApplication {

  @Bean
  StageCaller stageCaller(
      ChatClient.Builder client,
      ModelFallbackAdvisor fallback,
      GuardAdvisor guard,
      AgentModelProperties model) {
    return new StageCaller(
        client,
        fallback,
        guard,
        AnthropicChatOptions.builder()
            .model(model.pinnedId())
            .maxTokens(model.maxTokens())
            .effort(OutputConfig.Effort.of(model.effort()))
            .build());
  }
}
