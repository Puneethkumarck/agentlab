package com.agentlab.fixtures.architecture.toolsfromspringai.infrastructure;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.tool.ToolCallback;

public class SetsDefaultToolCallbacks {

  @SuppressWarnings("removal")
  public ChatClient client(ChatClient.Builder builder, ToolCallback tool) {
    return builder.defaultToolCallbacks(tool).build();
  }
}
