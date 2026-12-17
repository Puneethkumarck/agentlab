package com.agentlab.fixtures.architecture.modelreply.infrastructure;

import org.springframework.ai.chat.model.ChatResponse;

public class ReadsFirstResult {

  public String text(ChatResponse reply) {
    return reply.getResult().getOutput().getText();
  }
}
