package com.agentlab.newsdesk.test.recording;

import com.agentlab.newsdesk.domain.digest.DigestRun;
import com.agentlab.platform.test.recording.StageRequest;

import tools.jackson.databind.JsonNode;

import java.util.List;

public record RecordedRun(DigestRun run, List<StageRequest> requests, List<JsonNode> replies) {

  public RecordedRun {
    requests = List.copyOf(requests);
    replies = List.copyOf(replies);
  }
}
