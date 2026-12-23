package com.agentlab.newsdesk.domain.message;

import java.time.LocalDate;

public interface DailyAttempts {

  int of(LocalDate newsDay);

  int count(LocalDate newsDay);
}
