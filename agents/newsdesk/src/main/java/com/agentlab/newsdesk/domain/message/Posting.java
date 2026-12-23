package com.agentlab.newsdesk.domain.message;

import org.jspecify.annotations.Nullable;

public sealed interface Posting {

  MessageStatus status();

  default @Nullable String messageId() {
    return null;
  }

  record Sent(String messageId) implements Posting {

    @Override
    public MessageStatus status() {
      return MessageStatus.SENT;
    }
  }

  record Refused(String reason) implements Posting {

    @Override
    public MessageStatus status() {
      return MessageStatus.REFUSED;
    }
  }

  record Unknown(String reason) implements Posting {

    @Override
    public MessageStatus status() {
      return MessageStatus.UNKNOWN;
    }
  }
}
