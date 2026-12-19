package com.agentlab.newsdesk.domain.newsday;

import java.time.LocalDate;

public interface NewsDayProvider {

  NewsDay newsDay(LocalDate date);
}
