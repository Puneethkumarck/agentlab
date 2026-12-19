package com.agentlab.newsdesk.domain.digest;

import java.util.List;

public record StoryGroup(List<Integer> items, Category category) {

  public StoryGroup {
    items = List.copyOf(items);
  }
}
