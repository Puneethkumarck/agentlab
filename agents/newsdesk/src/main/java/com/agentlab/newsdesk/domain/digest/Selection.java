package com.agentlab.newsdesk.domain.digest;

import static java.util.stream.Collectors.toSet;

import com.agentlab.newsdesk.domain.newsday.FeedItem;
import com.agentlab.newsdesk.domain.newsday.NewsDay;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;

public record Selection(List<Integer> items) {

  public Selection {
    items = List.copyOf(items);
  }

  public boolean isEmpty() {
    return items.isEmpty();
  }

  public List<String> problems(NewsDay day) {
    var ofTheDay = day.items().stream().map(FeedItem::number).collect(toSet());
    var problems = new ArrayList<String>();
    items.stream()
        .distinct()
        .filter(item -> !ofTheDay.contains(item))
        .map("the selection names item %d, which is not an item of the day"::formatted)
        .forEach(problems::add);
    if (new HashSet<>(items).size() < items.size()) {
      problems.add("the selection names an item twice");
    }
    return List.copyOf(problems);
  }

  public List<FeedItem> of(NewsDay day) {
    return day.items().stream().filter(item -> items.contains(item.number())).toList();
  }
}
