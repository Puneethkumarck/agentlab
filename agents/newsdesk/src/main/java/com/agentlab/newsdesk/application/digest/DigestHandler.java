package com.agentlab.newsdesk.application.digest;

import com.agentlab.newsdesk.domain.digest.DigestEngine;
import com.agentlab.newsdesk.domain.digest.DigestQuery;
import com.agentlab.newsdesk.domain.digest.DigestResult;
import com.agentlab.newsdesk.domain.exceptions.NewsDayNotCapturedException;
import com.agentlab.newsdesk.domain.exceptions.NewsDayNotReadyException;
import com.agentlab.newsdesk.domain.exceptions.NewsDayTooManyGapsException;
import com.agentlab.newsdesk.domain.newsday.FeedGap;
import com.agentlab.newsdesk.domain.newsday.NewsDay;
import com.agentlab.newsdesk.domain.newsday.NewsDayProvider;
import com.agentlab.newsdesk.domain.newsday.NewsDayState;

import lombok.RequiredArgsConstructor;

import java.util.List;

import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class DigestHandler {

  private final NewsDayProvider newsDays;
  private final DigestEngine engine;

  public DigestResult digest(DigestQuery query) {
    return switch (newsDays.newsDay(query.date())) {
      case NewsDayState.NotCaptured notCaptured ->
          throw NewsDayNotCapturedException.on(notCaptured.date());
      case NewsDayState.NotReady notReady -> throw NewsDayNotReadyException.on(notReady.date());
      case NewsDayState.TooManyGaps refused ->
          throw NewsDayTooManyGapsException.on(
              refused.date(), refused.gaps().stream().map(FeedGap::feed).toList());
      case NewsDayState.Complete complete -> digest(complete.day(), query, List.of());
      case NewsDayState.Partial partial -> digest(partial.day(), query, partial.gaps());
    };
  }

  private DigestResult digest(NewsDay day, DigestQuery query, List<FeedGap> gaps) {
    var finished = engine.digest(day, query.variant(), query.fresh());
    return new DigestResult(finished.run(), finished.resumedFrom(), finished.builtAt(), gaps);
  }
}
