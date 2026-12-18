package com.agentlab.fixtures.architecture.toolsfromspringai.infrastructure;

import org.springframework.ai.chat.client.ChatClient;

public class PassesToolObjectToChatClient {

  public String ask(ChatClient client, Object toolObject) {
    return client.prompt().user("question").tools(toolObject).call().content();
  }
}
