package com.agentlab.newsdesk.domain.message;

import java.util.UUID;

public interface MessageRecordRepository {

  void begin(MessageRecord message);

  void end(UUID id, Posting posting);

  int endInterrupted();
}
