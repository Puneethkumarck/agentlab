package com.agentlab.research.infrastructure.config;

import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.research.test.config.WireMockProperties;

import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.ai.anthropic.AnthropicChatModel;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.ollama.OllamaChatModel;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

class ChatModelSelectionIntegrationTest {

  @DynamicPropertySource
  static void wireMock(DynamicPropertyRegistry registry) {
    WireMockProperties.register(registry);
  }

  @Nested
  @SpringBootTest
  class Default {

    @Autowired private ChatModel chatModel;

    @Test
    void shouldUseAnthropicWithoutChatModelSetting() {
      // then
      assertThat(chatModel).isInstanceOf(AnthropicChatModel.class);
    }
  }

  @Nested
  @SpringBootTest(properties = {"CHAT_MODEL=ollama", "CHAT_MODEL_ID=qwen3"})
  class Ollama {

    @Autowired private ChatModel chatModel;

    @Test
    void shouldUseOllamaWhenChatModelIsOllama() {
      // then
      assertThat(chatModel).isInstanceOf(OllamaChatModel.class);
    }
  }
}
