package com.agentlab.fixtures.architecture.springaiindomain.domain;

import org.springframework.ai.chat.client.ChatClient;

public class ChatClientInDomain {

  private final ChatClient chatClient;

  public ChatClientInDomain(ChatClient chatClient) {
    this.chatClient = chatClient;
  }

  public ChatClient chatClient() {
    return chatClient;
  }
}
