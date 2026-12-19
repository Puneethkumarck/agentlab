package com.agentlab.newsdesk.domain.newsday;

import static com.agentlab.newsdesk.domain.newsday.GapReason.MISSED_BETWEEN_CAPTURES;
import static com.agentlab.newsdesk.domain.newsday.GapReason.NOT_CAPTURED_AFTER_DAY;
import static com.agentlab.newsdesk.domain.newsday.GapReason.NO_ITEMS_CAPTURED;
import static com.agentlab.newsdesk.domain.newsday.GapReason.START_NOT_REACHED;
import static java.util.stream.Collectors.toSet;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import org.jspecify.annotations.Nullable;

record FeedHistory(boolean dated, List<Sighting> sightings) {

  static FeedHistory of(String feed, List<Capture> captures) {
    var dated =
        captures.stream()
            .flatMap(capture -> capture.pagesOf(feed))
            .flatMap(page -> page.items().stream())
            .anyMatch(FeedHistory::isDated);
    var sightings =
        captures.stream()
            .map(capture -> Sighting.of(feed, capture))
            .filter(sighting -> sighting.isUsable(dated))
            .toList();
    return new FeedHistory(dated, sightings);
  }

  Optional<GapReason> gap(Instant start, Instant end) {
    if (sightings.isEmpty()) {
      return Optional.of(NO_ITEMS_CAPTURED);
    }
    var startReached = false;
    var covered = false;
    Sighting previous = null;
    for (var sighting : sightings) {
      covered = reachesStart(sighting, start) || (covered && follows(sighting, previous));
      startReached |= covered;
      if (covered && !sighting.takenAt().isBefore(end)) {
        return Optional.empty();
      }
      previous = sighting;
    }
    if (!startReached) {
      return Optional.of(START_NOT_REACHED);
    }
    return Optional.of(
        sightings.getLast().takenAt().isBefore(end)
            ? NOT_CAPTURED_AFTER_DAY
            : MISSED_BETWEEN_CAPTURES);
  }

  private boolean reachesStart(Sighting sighting, Instant start) {
    return dated ? sighting.reachesBackTo(start) : sighting.takenAt().isBefore(start);
  }

  private boolean follows(Sighting sighting, @Nullable Sighting previous) {
    if (previous == null) {
      return false;
    }
    return dated ? sighting.reachesBackTo(previous.takenAt()) : sighting.sharesItemWith(previous);
  }

  private static boolean isDated(CapturedItem item) {
    return item.publishedAt() != null;
  }

  record Sighting(Instant takenAt, List<CapturedItem> items) {

    static Sighting of(String feed, Capture capture) {
      var upToFirstEmptyPage =
          capture
              .pagesOf(feed)
              .takeWhile(page -> !page.items().isEmpty())
              .flatMap(page -> page.items().stream())
              .toList();
      return new Sighting(capture.takenAt(), upToFirstEmptyPage);
    }

    boolean isUsable(boolean feedIsDated) {
      return items.stream().anyMatch(item -> !feedIsDated || isDated(item));
    }

    boolean reachesBackTo(Instant time) {
      return items.stream()
          .flatMap(item -> Optional.ofNullable(item.publishedAt()).stream())
          .anyMatch(publishedAt -> !publishedAt.isAfter(time));
    }

    boolean sharesItemWith(Sighting other) {
      var links = other.items().stream().map(CapturedItem::link).collect(toSet());
      return items.stream().map(CapturedItem::link).anyMatch(links::contains);
    }
  }
}
