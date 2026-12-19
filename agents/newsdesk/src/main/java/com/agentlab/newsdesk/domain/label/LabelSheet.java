package com.agentlab.newsdesk.domain.label;

import static java.util.stream.Collectors.toMap;
import static java.util.stream.Collectors.toUnmodifiableMap;

import com.agentlab.newsdesk.domain.newsday.FeedItem;
import com.agentlab.newsdesk.domain.newsday.ItemLink;
import com.agentlab.newsdesk.domain.newsday.NewsDay;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public record LabelSheet(List<LabelRow> rows) {

  public LabelSheet {
    rows = List.copyOf(rows);
  }

  public boolean hasLabels() {
    return rows.stream().anyMatch(LabelRow::isLabelled);
  }

  public List<String> problems(NewsDay day) {
    var numbers = day.items().stream().collect(toMap(FeedItem::link, FeedItem::number));
    var problems = new ArrayList<String>();
    var listed = new HashSet<ItemLink>();
    for (var row : rows) {
      var link = row.itemLink();
      var number = Optional.ofNullable(numbers.get(link));
      if (number.isEmpty()) {
        problems.add("%s is not an item of the day".formatted(link.value()));
      } else if (!listed.add(link)) {
        problems.add("item %d %s is listed twice".formatted(number.get(), link.value()));
      } else {
        row.problem()
            .map(problem -> "item %d %s %s".formatted(number.get(), link.value(), problem))
            .ifPresent(problems::add);
      }
    }
    day.items().stream()
        .filter(item -> !listed.contains(item.link()))
        .map(item ->
            "item %d %s is missing from the sheet".formatted(item.number(), item.link().value()))
        .forEach(problems::add);
    return List.copyOf(problems);
  }

  public Map<ItemLink, Label> labels() {
    return rows.stream()
        .collect(toUnmodifiableMap(LabelRow::itemLink, row -> row.label().orElseThrow()));
  }
}
