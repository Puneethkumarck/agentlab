package com.agentlab.newsdesk.application.digest;

import com.agentlab.newsdesk.application.config.NewsChannelProperties;
import com.agentlab.newsdesk.domain.newsday.NewsDayProvider;
import com.agentlab.newsdesk.domain.newsday.NewsDayState;

import lombok.RequiredArgsConstructor;

import java.time.LocalDate;
import java.util.Optional;
import java.util.stream.IntStream;

import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class NewestNewsDay {

  private final NewsDayProvider newsDays;
  private final NewsChannelProperties properties;

  public Optional<LocalDate> before(LocalDate today) {
    return IntStream.rangeClosed(1, properties.daysBack())
        .mapToObj(today::minusDays)
        .filter(this::canBeAskedFor)
        .findFirst();
  }

  private boolean canBeAskedFor(LocalDate day) {
    return switch (newsDays.newsDay(day)) {
      case NewsDayState.Complete _, NewsDayState.Partial _ -> true;
      case NewsDayState.NotCaptured _, NewsDayState.NotReady _, NewsDayState.TooManyGaps _ -> false;
    };
  }
}
