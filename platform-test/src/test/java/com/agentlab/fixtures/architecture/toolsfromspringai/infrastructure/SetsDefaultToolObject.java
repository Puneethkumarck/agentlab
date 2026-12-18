package com.agentlab.fixtures.architecture.toolsfromspringai.infrastructure;

import org.springframework.ai.chat.client.ChatClient;

public class SetsDefaultToolObject {

  public ChatClient client(ChatClient.Builder builder, Object toolObject) {
    return builder.defaultTools(toolObject).build();
  }
}
