package com.agentlab.newsdesk.infrastructure.corpus;

import com.agentlab.newsdesk.domain.newsday.NewsDay;
import com.agentlab.newsdesk.domain.newsday.NewsDayProvider;

import lombok.RequiredArgsConstructor;

import java.time.LocalDate;

import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
class CorpusNewsDayAdapter implements NewsDayProvider {

  private final CorpusReader corpus;

  @Override
  public NewsDay newsDay(LocalDate date) {
    return NewsDay.from(date, corpus.captures());
  }
}
