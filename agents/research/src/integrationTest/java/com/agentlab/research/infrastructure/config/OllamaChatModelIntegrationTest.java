package com.agentlab.research.infrastructure.config;

import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.research.ResearchIntegrationTest;
import com.agentlab.research.infrastructure.engine.ModelOptionsFactory;

import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.model.tool.ToolCallingChatOptions;
import org.springframework.ai.ollama.OllamaChatModel;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.TestPropertySource;

@TestPropertySource(properties = "CHAT_MODEL=ollama")
class OllamaChatModelIntegrationTest extends ResearchIntegrationTest {

  @Autowired private ChatModel chatModel;
  @Autowired private ModelOptionsFactory options;

  @Test
  void shouldUseOllamaWithItsOwnPinnedModelWhenChatModelIsOllama() {
    // given
    var expected = ToolCallingChatOptions.builder().model("qwen3:8b").maxTokens(8192).build();

    // when
    var researchOptions = options.forResearch().build();

    // then
    assertThat(chatModel).isInstanceOf(OllamaChatModel.class);
    assertThat(researchOptions).usingRecursiveComparison().isEqualTo(expected);
  }
}
