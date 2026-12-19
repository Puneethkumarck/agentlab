package com.agentlab.newsdesk.domain.digest;

import com.agentlab.newsdesk.domain.newsday.FeedItem;

import java.util.List;

public record Story(
    Category category, List<Topic> topics, String summary, List<FeedItem> citations) {

  public Story {
    topics = List.copyOf(topics);
    citations = List.copyOf(citations);
  }
}
