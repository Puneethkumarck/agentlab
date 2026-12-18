package com.agentlab.platform.test.recording;

import tools.jackson.databind.JsonNode;

import java.time.LocalDate;
import java.util.List;
import java.util.TreeSet;

/**
 * Raw {@code /v1/messages} response bodies a real model sent for one scenario, stamped with the
 * model they came from and the day they were recorded (AG-X6).
 */
public record ModelRecording(
    String scenario, String question, String model, LocalDate recordedAt, List<JsonNode> replies) {

  public ModelRecording {
    replies = List.copyOf(replies);
  }

  public static ModelRecording of(
      String scenario, String question, LocalDate recordedAt, List<JsonNode> replies) {
    if (replies.isEmpty()) {
      throw new IllegalArgumentException("Recording %s: no replies".formatted(scenario));
    }
    var models = new TreeSet<String>();
    replies.forEach(reply -> models.add(reply.path("model").asString("")));
    if (models.size() != 1 || models.first().isBlank()) {
      throw new IllegalArgumentException(
          "Recording %s: the replies come from more than one model: %s"
              .formatted(scenario, models));
    }
    return new ModelRecording(scenario, question, models.first(), recordedAt, replies);
  }

  public List<String> bodies() {
    return replies.stream().map(JsonNode::toString).toList();
  }
}
