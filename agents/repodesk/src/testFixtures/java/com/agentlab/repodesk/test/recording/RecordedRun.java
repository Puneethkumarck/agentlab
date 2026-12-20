package com.agentlab.repodesk.test.recording;

import com.agentlab.repodesk.test.slack.SlackAction;

import tools.jackson.databind.JsonNode;

import java.util.List;

public record RecordedRun(
    List<SlackAction> actions, List<JsonNode> replies, List<JsonNode> decisions) {

  public RecordedRun {
    actions = List.copyOf(actions);
    replies = List.copyOf(replies);
    decisions = List.copyOf(decisions);
  }
}
