package com.agentlab.research.test.recording;

import tools.jackson.databind.JsonNode;

import java.util.List;

public record RecordedRun(
    String outcome,
    int citations,
    List<JsonNode> replies,
    List<String> stubbedToolRequests,
    List<String> unmatchedToolRequests) {

  public RecordedRun {
    replies = List.copyOf(replies);
    stubbedToolRequests = List.copyOf(stubbedToolRequests);
    unmatchedToolRequests = List.copyOf(unmatchedToolRequests);
  }
}
