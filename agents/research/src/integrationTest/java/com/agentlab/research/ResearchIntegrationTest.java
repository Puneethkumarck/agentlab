package com.agentlab.research;

import com.agentlab.research.infrastructure.engine.ModelOptionsFactory;
import com.agentlab.research.test.config.FixedClockConfiguration;
import com.agentlab.research.test.config.WireMockProperties;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

@SpringBootTest
@ActiveProfiles("test")
@Import(FixedClockConfiguration.class)
public abstract class ResearchIntegrationTest {

  @Autowired protected ChatClient researchChatClient;
  @Autowired protected ModelOptionsFactory options;

  @DynamicPropertySource
  static void wireMock(DynamicPropertyRegistry registry) {
    WireMockProperties.register(registry);
  }

  protected String ask() {
    return researchChatClient
        .prompt()
        .user("question")
        .options(options.forResearch())
        .call()
        .content();
  }
}
