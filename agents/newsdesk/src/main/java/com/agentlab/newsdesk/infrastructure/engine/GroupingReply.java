package com.agentlab.newsdesk.infrastructure.engine;

import com.agentlab.newsdesk.domain.digest.Category;

import com.fasterxml.jackson.annotation.JsonPropertyOrder;

import java.util.List;

public record GroupingReply(List<GroupReply> stories) {

  @JsonPropertyOrder({"items", "category"})
  public record GroupReply(List<Integer> items, Category category) {}
}
