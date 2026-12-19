package com.agentlab.newsdesk.test.recording;

import com.agentlab.newsdesk.domain.digest.DigestRun;

import tools.jackson.databind.JsonNode;

import java.util.List;

public record RecordedRun(DigestRun run, List<JsonNode> replies) {

  public RecordedRun {
    replies = List.copyOf(replies);
  }
}
