package com.agentlab.newsdesk.application.digest;

import com.agentlab.newsdesk.application.config.NewsChannelProperties;
import com.agentlab.newsdesk.domain.newsday.NewsDayProvider;
import com.agentlab.newsdesk.domain.newsday.NewsDayState;

import lombok.RequiredArgsConstructor;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.stream.IntStream;

import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class RecentNewsDays {

  private final NewsDayProvider newsDays;
  private final NewsChannelProperties properties;

  public Optional<LocalDate> newestReadyBefore(LocalDate today) {
    return before(today).reversed().stream().filter(this::canBeAskedFor).findFirst();
  }

  public List<LocalDate> before(LocalDate today) {
    var daysBack = properties.daysBack();
    return IntStream.range(0, daysBack).mapToObj(day -> today.minusDays(daysBack - day)).toList();
  }

  private boolean canBeAskedFor(LocalDate day) {
    return switch (newsDays.newsDay(day)) {
      case NewsDayState.Complete _, NewsDayState.Partial _ -> true;
      case NewsDayState.NotCaptured _, NewsDayState.NotReady _, NewsDayState.TooManyGaps _ -> false;
    };
  }
}
