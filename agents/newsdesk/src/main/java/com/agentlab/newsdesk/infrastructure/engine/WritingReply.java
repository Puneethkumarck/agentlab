package com.agentlab.newsdesk.infrastructure.engine;

import com.agentlab.newsdesk.domain.digest.Topic;

import com.fasterxml.jackson.annotation.JsonPropertyOrder;

import java.util.List;

public record WritingReply(List<TextReply> stories) {

  @JsonPropertyOrder({"story", "topics", "summary"})
  public record TextReply(int story, List<Topic> topics, String summary) {}
}
