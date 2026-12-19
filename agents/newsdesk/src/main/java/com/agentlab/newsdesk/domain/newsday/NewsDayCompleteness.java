package com.agentlab.newsdesk.domain.newsday;

import static java.time.ZoneOffset.UTC;
import static java.util.stream.Collectors.toCollection;
import static java.util.stream.Collectors.toSet;

import com.agentlab.newsdesk.domain.newsday.NewsDayState.Complete;
import com.agentlab.newsdesk.domain.newsday.NewsDayState.NotCaptured;
import com.agentlab.newsdesk.domain.newsday.NewsDayState.NotReady;
import com.agentlab.newsdesk.domain.newsday.NewsDayState.Partial;
import com.agentlab.newsdesk.domain.newsday.NewsDayState.TooManyGaps;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.SortedSet;
import java.util.TreeSet;
import java.util.stream.IntStream;

public record NewsDayCompleteness(Duration deadline, BigDecimal maxGapShare) {

  public Instant deadlineOf(LocalDate date) {
    return endOf(date).plus(deadline);
  }

  public NewsDayState stateOf(LocalDate date, List<Capture> allCaptures, boolean deadlinePassed) {
    var captures =
        allCaptures.stream()
            .filter(capture -> !capture.takenAt().isAfter(deadlineOf(date)))
            .toList();
    if (isNotCaptured(date, captures, deadlinePassed)) {
      return new NotCaptured(date);
    }
    return IntStream.rangeClosed(1, captures.size())
        .mapToObj(count -> captures.subList(0, count))
        .filter(upTo -> !upTo.getLast().takenAt().isBefore(endOf(date)))
        .filter(upTo -> gaps(date, upTo).isEmpty())
        .findFirst()
        .<NewsDayState>map(upTo -> new Complete(NewsDay.from(date, upTo)))
        .orElseGet(() -> incomplete(date, captures, deadlinePassed));
  }

  private static boolean isNotCaptured(
      LocalDate date, List<Capture> captures, boolean deadlinePassed) {
    if (captures.isEmpty() || !captures.getFirst().takenAt().isBefore(endOf(date))) {
      return true;
    }
    return !deadlinePassed && captures.getLast().takenAt().isBefore(startOf(date));
  }

  private NewsDayState incomplete(LocalDate date, List<Capture> captures, boolean deadlinePassed) {
    var gaps = gaps(date, captures);
    if (!deadlinePassed) {
      return new NotReady(date, gaps);
    }
    var allowed = maxGapShare.multiply(BigDecimal.valueOf(feedsAround(date, captures).size()));
    return BigDecimal.valueOf(gaps.size()).compareTo(allowed) <= 0
        ? new Partial(NewsDay.from(date, withoutUnknownAges(captures, gaps)), gaps)
        : new TooManyGaps(date, gaps);
  }

  private static List<FeedGap> gaps(LocalDate date, List<Capture> captures) {
    return feedsAround(date, captures).stream()
        .flatMap(feed ->
            FeedHistory.of(feed, captures).gap(startOf(date), endOf(date)).stream()
                .map(reason -> new FeedGap(feed, reason)))
        .toList();
  }

  private static SortedSet<String> feedsAround(LocalDate date, List<Capture> captures) {
    var before =
        captures.stream().filter(capture -> capture.takenAt().isBefore(startOf(date))).count();
    return captures.stream()
        .skip(Math.max(0, before - 1))
        .flatMap(capture -> capture.feeds().stream())
        .map(CapturedFeed::name)
        .collect(toCollection(TreeSet::new));
  }

  private static List<Capture> withoutUnknownAges(List<Capture> captures, List<FeedGap> gaps) {
    var unknown =
        gaps.stream()
            .map(FeedGap::feed)
            .filter(feed -> !FeedHistory.of(feed, captures).dated())
            .collect(toSet());
    return captures.stream().map(capture -> capture.without(unknown)).toList();
  }

  private static Instant startOf(LocalDate date) {
    return date.atStartOfDay().toInstant(UTC);
  }

  private static Instant endOf(LocalDate date) {
    return startOf(date.plusDays(1));
  }
}
