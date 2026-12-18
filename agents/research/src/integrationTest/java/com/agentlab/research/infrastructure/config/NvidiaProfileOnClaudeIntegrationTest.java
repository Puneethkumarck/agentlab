package com.agentlab.research.infrastructure.config;

import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.research.ResearchIntegrationTest;
import com.agentlab.research.test.context.OpenAiBeans;

import org.junit.jupiter.api.Test;
import org.springframework.ai.anthropic.AnthropicChatModel;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationContext;
import org.springframework.test.context.ActiveProfiles;

@ActiveProfiles("nvidia")
class NvidiaProfileOnClaudeIntegrationTest extends ResearchIntegrationTest {

  @Autowired private ApplicationContext context;
  @Autowired private ChatModel chatModel;

  @Test
  void shouldRunOnClaudeWithNoOpenAiBeanWhenNvidiaProfileIsActiveWithoutChatModel() {
    // when
    var openAiBeans = OpenAiBeans.in(context);

    // then
    assertThat(chatModel).isInstanceOf(AnthropicChatModel.class);
    assertThat(openAiBeans).isEmpty();
  }
}
