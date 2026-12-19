package com.agentlab.platform.screening;

import com.agentlab.platform.advisor.GuardAdvisor;
import com.agentlab.platform.advisor.ModelFallbackAdvisor;
import com.agentlab.platform.advisor.ScreeningModelAdvisor;
import com.agentlab.platform.model.AgentModelProperties;
import com.agentlab.platform.stage.StageCaller;

import com.anthropic.models.messages.OutputConfig;
import io.opentelemetry.sdk.testing.exporter.InMemorySpanExporter;

import org.springframework.ai.anthropic.AnthropicChatOptions;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

@SpringBootApplication
class ScreeningTestApplication {

  @Bean
  StageCaller answering(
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

  @Bean
  StageCaller screening(
      ChatClient.Builder client,
      ScreeningModelAdvisor screening,
      GuardAdvisor guard,
      AgentModelProperties model) {
    var settings = model.screeningModel().orElseThrow();
    return new StageCaller(
        client,
        screening,
        guard,
        AnthropicChatOptions.builder()
            .model(settings.id())
            .maxTokens(settings.maxTokens())
            .effort(OutputConfig.Effort.of(settings.effort()))
            .build());
  }

  @Bean
  InMemorySpanExporter inMemorySpanExporter() {
    return InMemorySpanExporter.create();
  }
}
