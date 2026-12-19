package com.agentlab.newsdesk.domain.newsday;

import java.time.LocalDate;

public interface NewsDayProvider {

  NewsDayState newsDay(LocalDate date);
}
