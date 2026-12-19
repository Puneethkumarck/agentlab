package com.agentlab.newsdesk.domain.newsday;

import java.time.LocalDate;
import java.util.List;

public sealed interface NewsDayState {

  record NotCaptured(LocalDate date) implements NewsDayState {}

  record NotReady(LocalDate date, List<FeedGap> gaps) implements NewsDayState {

    public NotReady {
      gaps = List.copyOf(gaps);
    }
  }

  record Complete(NewsDay day) implements NewsDayState {}

  record Partial(NewsDay day, List<FeedGap> gaps) implements NewsDayState {

    public Partial {
      gaps = List.copyOf(gaps);
    }
  }

  record TooManyGaps(LocalDate date, List<FeedGap> gaps) implements NewsDayState {

    public TooManyGaps {
      gaps = List.copyOf(gaps);
    }
  }
}
