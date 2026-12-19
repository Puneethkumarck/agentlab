package com.agentlab.newsdesk.infrastructure.corpus;

import com.agentlab.newsdesk.domain.newsday.NewsDayCompleteness;
import com.agentlab.newsdesk.domain.newsday.NewsDayProvider;
import com.agentlab.newsdesk.domain.newsday.NewsDayState;

import lombok.RequiredArgsConstructor;

import java.time.LocalDate;

import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
class CorpusNewsDayAdapter implements NewsDayProvider {

  private final CorpusReader corpus;
  private final NewsDayCompleteness completeness;

  @Override
  public NewsDayState newsDay(LocalDate date) {
    var deadline = completeness.deadlineOf(date);
    return completeness.stateOf(
        date, corpus.capturesUpTo(deadline), corpus.hasCaptureAfter(deadline));
  }
}
