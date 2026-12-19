package com.agentlab.newsdesk.test.fixtures;

import static java.util.stream.Collectors.joining;
import static lombok.AccessLevel.PRIVATE;

import com.agentlab.newsdesk.domain.label.LabelRow;
import com.agentlab.newsdesk.domain.label.LabelSheet;
import com.agentlab.newsdesk.domain.newsday.FeedItem;
import com.agentlab.newsdesk.domain.newsday.ItemLink;
import com.agentlab.newsdesk.domain.newsday.NewsDay;
import com.agentlab.newsdesk.domain.newsday.NewsDayState;

import lombok.NoArgsConstructor;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;
import java.util.stream.IntStream;

@NoArgsConstructor(access = PRIVATE)
public final class LabelFixtures {

  public static final LocalDate DATE = LocalDate.parse("2026-02-10");

  public static NewsDay dayTitled(String... titles) {
    return new NewsDay(
        DATE,
        IntStream.range(0, titles.length)
            .mapToObj(index -> item(index + 1, titles[index], "A teaser."))
            .toList());
  }

  public static NewsDay dayOf(int items) {
    return dayTitled(
        IntStream.rangeClosed(1, items).mapToObj("Title %d"::formatted).toArray(String[]::new));
  }

  public static NewsDay dayWithTitleAndTeaser(String text) {
    return new NewsDay(DATE, List.of(item(1, text, text)));
  }

  public static String linkOf(int number) {
    return "https://ledger.example/" + number;
  }

  public static LabelRow row(int number, String inScope, String category) {
    return new LabelRow(linkOf(number), inScope, category);
  }

  public static LabelSheet sheet(String... marks) {
    return new LabelSheet(
        IntStream.range(0, marks.length)
            .mapToObj(index -> {
              var parts = Arrays.asList(marks[index].split(" ", -1));
              return row(index + 1, parts.getFirst(), parts.size() > 1 ? parts.get(1) : "");
            })
            .toList());
  }

  public static LabelSheet sheetOf(LabelRow... rows) {
    return new LabelSheet(List.of(rows));
  }

  public static String gapsOf(NewsDayState state) {
    var gaps =
        switch (state) {
          case NewsDayState.NotReady notReady -> notReady.gaps();
          case NewsDayState.TooManyGaps tooMany -> tooMany.gaps();
          default -> throw new IllegalArgumentException("No gaps in " + state);
        };
    return gaps.stream().map(gap -> gap.feed() + " " + gap.reason()).collect(joining(", "));
  }

  private static FeedItem item(int number, String title, String teaser) {
    var time = Instant.parse("2026-02-10T08:00:00Z");
    return new FeedItem(number, "ledger", new ItemLink(linkOf(number)), title, teaser, time, time);
  }
}
