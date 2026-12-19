package com.agentlab.newsdesk.domain.newsday;

import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;

public record Capture(Instant takenAt, List<CapturedFeed> feeds) {

  public Capture {
    feeds = List.copyOf(feeds);
  }

  Stream<CapturedFeed> pagesOf(String feed) {
    return feeds.stream().filter(page -> page.name().equals(feed));
  }

  Capture without(Set<String> excluded) {
    return new Capture(
        takenAt, feeds.stream().filter(feed -> !excluded.contains(feed.name())).toList());
  }
}
