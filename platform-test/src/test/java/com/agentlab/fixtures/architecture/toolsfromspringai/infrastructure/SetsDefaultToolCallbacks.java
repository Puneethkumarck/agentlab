package com.agentlab.fixtures.architecture.toolsfromspringai.infrastructure;

import java.util.List;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.ai.tool.ToolCallbackProvider;

// The rule has to refuse the deprecated overloads, so this fixture calls them.
@SuppressWarnings("removal")
public class SetsDefaultToolCallbacks {

  public void set(ChatClient.Builder builder, ToolCallback tool, ToolCallbackProvider provider) {
    builder.defaultToolCallbacks(tool);
    builder.defaultToolCallbacks(List.of(tool));
    builder.defaultToolCallbacks(provider);
  }
}
