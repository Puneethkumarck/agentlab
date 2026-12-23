package com.agentlab.newsdesk.domain.message;

import java.time.LocalDate;

public interface RequestCounter {

  boolean countUpTo(LocalDate day, int limit);
}
