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

  record NoNews(LocalDate newsDay, List<String> feedsWithGap) implements DigestMessage {

    public NoNews {
      feedsWithGap = List.copyOf(feedsWithGap);
    }
  }
}
