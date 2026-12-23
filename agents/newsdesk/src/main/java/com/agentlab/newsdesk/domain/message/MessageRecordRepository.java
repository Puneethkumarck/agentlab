package com.agentlab.newsdesk.domain.message;

import java.time.LocalDate;
import java.util.UUID;

public interface MessageRecordRepository {

  void begin(MessageRecord message);

  boolean beginUnlessSent(MessageRecord message);

  boolean isSent(LocalDate newsDay);

  void end(UUID id, Posting posting);

  int endInterrupted();
}
