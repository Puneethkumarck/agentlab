package com.agentlab.newsdesk.domain.message;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface MessageRecordRepository {

  void begin(MessageRecord message);

  boolean beginUnlessSent(MessageRecord message);

  boolean isSent(LocalDate newsDay);

  void end(UUID id, Posting posting);

  List<MessageStarter> endInterrupted();

  Optional<Instant> lastDailySentAt(int daysBack);
}
