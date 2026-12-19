package com.agentlab.newsdesk.domain.newsday;

import java.time.Instant;
import java.util.List;

public record Capture(Instant takenAt, List<CapturedFeed> feeds) {

  public Capture {
    feeds = List.copyOf(feeds);
  }
}
