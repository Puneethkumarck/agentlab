package com.agentlab.newsdesk.domain.message;

public interface MessageTelemetry {

  void ended(MessageStarter startedBy, MessageStatus status);
}
