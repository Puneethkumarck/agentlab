package com.agentlab.newsdesk.infrastructure.engine;

import com.agentlab.newsdesk.domain.digest.Category;
import com.agentlab.newsdesk.domain.digest.Topic;

import com.fasterxml.jackson.annotation.JsonPropertyOrder;

import java.util.List;

@JsonPropertyOrder({"stories", "storiesNotShown"})
public record DigestReply(List<StoryReply> stories, int storiesNotShown) {

  @JsonPropertyOrder({"citations", "category", "topics", "summary"})
  public record StoryReply(
      List<Integer> citations, Category category, List<Topic> topics, String summary) {}
}
