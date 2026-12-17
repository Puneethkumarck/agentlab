package com.agentlab.fixtures.architecture.compliant.infrastructure.engine;

import com.agentlab.fixtures.architecture.compliant.application.config.ResearchProperties;
import com.agentlab.fixtures.architecture.compliant.domain.Question;
import com.agentlab.fixtures.architecture.compliant.domain.ResearchEngine;

import org.springframework.ai.chat.client.ChatClient;

public class ChatClientResearchAdapter implements ResearchEngine {

  private final ChatClient chatClient;
  private final ResearchProperties properties;

  public ChatClientResearchAdapter(ChatClient chatClient, ResearchProperties properties) {
    this.chatClient = chatClient;
    this.properties = properties;
  }

  @Override
  public String research(Question question) {
    return chatClient.prompt(question.text() + properties.maxSteps()).call().content();
  }
}
