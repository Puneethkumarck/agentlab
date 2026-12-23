package com.agentlab.newsdesk.domain.message;

import org.jspecify.annotations.Nullable;

public sealed interface Posting {

  MessageStatus status();

  int attempts();

  default @Nullable String messageId() {
    return null;
  }

  record Sent(String messageId, int attempts) implements Posting {

    @Override
    public MessageStatus status() {
      return MessageStatus.SENT;
    }
  }

  record Refused(String reason, int attempts) implements Posting {

    @Override
    public MessageStatus status() {
      return MessageStatus.REFUSED;
    }
  }

  record Unknown(String reason, int attempts) implements Posting {

    @Override
    public MessageStatus status() {
      return MessageStatus.UNKNOWN;
    }
  }
}
