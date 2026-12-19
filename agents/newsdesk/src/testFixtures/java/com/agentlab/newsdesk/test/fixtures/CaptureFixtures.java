package com.agentlab.newsdesk.test.fixtures;

import static lombok.AccessLevel.PRIVATE;

import com.agentlab.newsdesk.domain.newsday.Capture;
import com.agentlab.newsdesk.domain.newsday.CapturedFeed;
import com.agentlab.newsdesk.domain.newsday.CapturedItem;
import com.agentlab.newsdesk.domain.newsday.FeedItem;
import com.agentlab.newsdesk.domain.newsday.ItemLink;

import lombok.NoArgsConstructor;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

@NoArgsConstructor(access = PRIVATE)
public final class CaptureFixtures {

  public static final LocalDate SOME_DAY = LocalDate.parse("2026-05-12");
  public static final Instant DAY_BEFORE_EVENING = Instant.parse("2026-05-11T18:00:00Z");
  public static final Instant MORNING = Instant.parse("2026-05-12T06:00:00Z");
  public static final Instant NOON = Instant.parse("2026-05-12T12:00:00Z");
  public static final Instant EVENING = Instant.parse("2026-05-12T18:00:00Z");
  public static final Instant NEXT_MORNING = Instant.parse("2026-05-13T06:00:00Z");
  public static final String SOME_TEASER = "A teaser.";

  public static Capture capture(Instant takenAt, CapturedFeed... feeds) {
    return new Capture(takenAt, List.of(feeds));
  }

  public static CapturedFeed feed(String name, CapturedItem... items) {
    return new CapturedFeed(name, List.of(items));
  }

  public static CapturedItem dated(String path, String title, Instant publishedAt) {
    return new CapturedItem(link(path), title, SOME_TEASER, publishedAt);
  }

  public static CapturedItem undated(String path, String title) {
    return new CapturedItem(link(path), title, SOME_TEASER, null);
  }

  public static FeedItem datedItem(
      int number, String feed, String path, String title, Instant publishedAt, Instant capturedAt) {
    return new FeedItem(number, feed, link(path), title, SOME_TEASER, publishedAt, capturedAt);
  }

  public static FeedItem undatedItem(
      int number, String feed, String path, String title, Instant capturedAt) {
    return new FeedItem(number, feed, link(path), title, SOME_TEASER, null, capturedAt);
  }

  public static ItemLink link(String path) {
    return new ItemLink("https://news.example/" + path);
  }
}
