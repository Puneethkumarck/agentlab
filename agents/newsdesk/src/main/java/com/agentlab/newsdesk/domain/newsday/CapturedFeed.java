package com.agentlab.newsdesk.domain.newsday;

import java.util.List;

public record CapturedFeed(String name, List<CapturedItem> items) {

  public CapturedFeed {
    items = List.copyOf(items);
  }
}
