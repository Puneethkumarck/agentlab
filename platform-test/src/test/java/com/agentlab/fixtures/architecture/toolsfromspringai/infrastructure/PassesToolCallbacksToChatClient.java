package com.agentlab.fixtures.architecture.toolsfromspringai.infrastructure;

import java.util.List;

import org.springframework.ai.chat.client.ChatClient.ChatClientRequestSpec;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.ai.tool.ToolCallbackProvider;

// The rule has to refuse the deprecated overloads, so this fixture calls them.
@SuppressWarnings("removal")
public class PassesToolCallbacksToChatClient {

  public void pass(
      ChatClientRequestSpec request, ToolCallback tool, ToolCallbackProvider provider) {
    request.toolCallbacks(tool);
    request.toolCallbacks(List.of(tool));
    request.toolCallbacks(provider);
  }
}
