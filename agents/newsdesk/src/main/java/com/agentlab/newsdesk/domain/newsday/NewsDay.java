package com.agentlab.newsdesk.domain.newsday;

import static java.time.ZoneOffset.UTC;
import static java.util.Comparator.comparing;

import java.time.Instant;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.stream.IntStream;

public record NewsDay(LocalDate date, List<FeedItem> items) {

  public NewsDay {
    items = List.copyOf(items);
  }

  public static NewsDay from(LocalDate date, List<Capture> captures) {
    var feedStarts = new HashMap<String, Instant>();
    var seen = new HashSet<FeedLink>();
    var ofTheDay = new LinkedHashMap<ItemLink, Copy>();
    for (var copy : earliestFirst(captures)) {
      var feedStart = feedStarts.computeIfAbsent(copy.feed(), feed -> copy.takenAt());
      var firstSighting = seen.add(new FeedLink(copy.feed(), copy.item().link()));
      var ageKnown = copy.isDated() || (firstSighting && copy.takenAt().isAfter(feedStart));
      if (ageKnown && copy.day().equals(date)) {
        ofTheDay.putIfAbsent(copy.item().link(), copy);
      }
    }
    return new NewsDay(date, numbered(List.copyOf(ofTheDay.values())));
  }

  private static List<Copy> earliestFirst(List<Capture> captures) {
    return captures.stream()
        .flatMap(capture ->
            capture.feeds().stream()
                .flatMap(feed ->
                    feed.items().stream()
                        .map(item -> new Copy(feed.name(), item, capture.takenAt()))))
        .sorted(comparing(Copy::takenAt).thenComparing(Copy::feed))
        .toList();
  }

  private static List<FeedItem> numbered(List<Copy> copies) {
    var ordered =
        copies.stream()
            .sorted(
                comparing(Copy::time)
                    .thenComparing(Copy::feed)
                    .thenComparing(copy -> copy.item().link().value()))
            .toList();
    return IntStream.range(0, ordered.size())
        .mapToObj(index -> ordered.get(index).numbered(index + 1))
        .toList();
  }

  private record FeedLink(String feed, ItemLink link) {}

  private record Copy(String feed, CapturedItem item, Instant takenAt) {

    boolean isDated() {
      return item.publishedAt() != null;
    }

    Instant time() {
      var publishedAt = item.publishedAt();
      return publishedAt == null ? takenAt : publishedAt;
    }

    LocalDate day() {
      return LocalDate.ofInstant(time(), UTC);
    }

    FeedItem numbered(int number) {
      return new FeedItem(
          number, feed, item.link(), item.title(), item.teaser(), item.publishedAt(), takenAt);
    }
  }
}
