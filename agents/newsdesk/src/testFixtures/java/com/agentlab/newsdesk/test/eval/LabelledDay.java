package com.agentlab.newsdesk.test.eval;

import static java.util.stream.Collectors.toUnmodifiableSet;

import com.agentlab.newsdesk.domain.label.Label;
import com.agentlab.newsdesk.domain.newsday.FeedItem;
import com.agentlab.newsdesk.domain.newsday.ItemLink;
import com.agentlab.newsdesk.domain.newsday.NewsDay;

import java.util.Map;
import java.util.Objects;
import java.util.Set;

public record LabelledDay(NewsDay day, Map<ItemLink, Label> labels) {

  public LabelledDay {
    labels = Map.copyOf(labels);
  }

  public Set<Integer> inScope() {
    return day.items().stream()
        .filter(item -> labelOf(item).inScope())
        .map(FeedItem::number)
        .collect(toUnmodifiableSet());
  }

  public Label label(int number) {
    return labelOf(day.items().get(number - 1));
  }

  private Label labelOf(FeedItem item) {
    return Objects.requireNonNull(labels.get(item.link()));
  }
}
