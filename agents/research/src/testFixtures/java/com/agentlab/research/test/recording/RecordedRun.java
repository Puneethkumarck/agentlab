package com.agentlab.research.test.recording;

import tools.jackson.databind.JsonNode;

import java.util.List;

/**
 * What one recorded scenario's run left: its outcome and citations, the replies, how many tool
 * requests reached the WireMock stubs, and those no stub matched.
 */
public record RecordedRun(
    String outcome,
    int citations,
    List<JsonNode> replies,
    int stubbedToolRequests,
    List<String> unmatchedToolRequests) {

  public RecordedRun {
    replies = List.copyOf(replies);
    unmatchedToolRequests = List.copyOf(unmatchedToolRequests);
  }
}
