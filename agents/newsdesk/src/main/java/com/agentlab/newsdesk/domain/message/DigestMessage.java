package com.agentlab.newsdesk.domain.message;

import com.agentlab.newsdesk.domain.digest.Digest;

import java.time.LocalDate;
import java.util.List;

public sealed interface DigestMessage {

  LocalDate newsDay();

  List<String> feedsWithGap();

  record Stories(LocalDate newsDay, Digest digest, List<String> feedsWithGap)
      implements DigestMessage {

    public Stories {
      feedsWithGap = List.copyOf(feedsWithGap);
    }
  }

  record TooManyGaps(LocalDate newsDay, List<String> feedsWithGap) implements DigestMessage {
    public TooManyGaps {
      feedsWithGap = List.copyOf(feedsWithGap);
    }
  }

  record GivenUp(LocalDate newsDay) implements DigestMessage {
    @Override
    public List<String> feedsWithGap() {
      return List.of();
    }
  }

  record NoNews(LocalDate newsDay, List<String> feedsWithGap) implements DigestMessage {

    public NoNews {
      feedsWithGap = List.copyOf(feedsWithGap);
    }
  }
}
