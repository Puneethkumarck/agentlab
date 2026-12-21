package com.agentlab.fixtures.architecture.toolsfromspringai.infrastructure;

import java.util.List;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.tool.ToolCallback;

public class PassesToolCallbacksToChatClient {

  @SuppressWarnings("removal")
  public String ask(ChatClient client, List<ToolCallback> tools) {
    return client.prompt().user("question").toolCallbacks(tools).call().content();
  }
}
