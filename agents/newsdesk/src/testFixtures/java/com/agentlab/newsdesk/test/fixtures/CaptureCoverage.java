package com.agentlab.newsdesk.test.fixtures;

import static java.time.ZoneOffset.UTC;
import static lombok.AccessLevel.PRIVATE;

import com.agentlab.newsdesk.domain.newsday.Capture;
import com.agentlab.newsdesk.domain.newsday.CapturedItem;

import lombok.NoArgsConstructor;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.TreeMap;

@NoArgsConstructor(access = PRIVATE)
public final class CaptureCoverage {

  public static List<String> gaps(LocalDate day, List<Capture> captures) {
    var start = day.atStartOfDay().toInstant(UTC);
    var end = start.plus(Duration.ofDays(1));
    var around =
        captures.stream()
            .filter(capture -> capture.takenAt().isAfter(start.minus(Duration.ofDays(1))))
            .filter(capture -> capture.takenAt().isBefore(end.plus(Duration.ofDays(1))))
            .toList();
    if (around.isEmpty()
        || !around.getFirst().takenAt().isBefore(start)
        || around.getLast().takenAt().isBefore(end)) {
      return List.of("no capture on both sides of the day");
    }
    var firstTakenAt = around.getFirst().takenAt();
    return around.stream().flatMap(capture -> shortFeeds(capture, firstTakenAt).stream()).toList();
  }

  private static List<String> shortFeeds(Capture capture, Instant reach) {
    var publishTimes = new TreeMap<String, List<Instant>>();
    for (var feed : capture.feeds()) {
      feed.items().stream()
          .map(CapturedItem::publishedAt)
          .filter(Objects::nonNull)
          .forEach(time ->
              publishTimes.computeIfAbsent(feed.name(), name -> new ArrayList<>()).add(time));
    }
    return publishTimes.entrySet().stream()
        .filter(feed -> feed.getValue().stream().noneMatch(time -> time.isBefore(reach)))
        .map(feed -> "%s at %s".formatted(feed.getKey(), capture.takenAt()))
        .toList();
  }
}
