package com.agentlab.platform.test.recording;

import com.fasterxml.jackson.annotation.JsonInclude;
import tools.jackson.databind.JsonNode;

import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import java.util.TreeSet;

public record ModelRecording(
    String scenario,
    String question,
    String model,
    LocalDate recordedAt,
    @JsonInclude(JsonInclude.Include.NON_EMPTY) List<StageRequest> requests,
    List<JsonNode> replies) {

  public ModelRecording {
    requests = List.copyOf(Objects.requireNonNullElse(requests, List.of()));
    replies = List.copyOf(replies);
    if (!requests.isEmpty() && requests.size() != replies.size()) {
      throw new IllegalArgumentException(
          "Recording %s: %d stage requests for %d replies"
              .formatted(scenario, requests.size(), replies.size()));
    }
  }

  public static ModelRecording of(
      String scenario, String question, LocalDate recordedAt, List<JsonNode> replies) {
    return of(scenario, question, recordedAt, List.of(), replies);
  }

  public static ModelRecording of(
      String scenario,
      String question,
      LocalDate recordedAt,
      List<StageRequest> requests,
      List<JsonNode> replies) {
    if (replies.isEmpty()) {
      throw new IllegalArgumentException("Recording %s: no replies".formatted(scenario));
    }
    var models = new TreeSet<String>();
    replies.forEach(reply -> models.add(reply.path("model").asString("")));
    if (models.contains("")) {
      throw new IllegalArgumentException(
          "Recording %s: a reply names no model".formatted(scenario));
    }
    if (models.size() != 1) {
      throw new IllegalArgumentException(
          "Recording %s: the replies come from more than one model: %s"
              .formatted(scenario, models));
    }
    return new ModelRecording(scenario, question, models.first(), recordedAt, requests, replies);
  }

  public List<String> bodies() {
    return replies.stream().map(JsonNode::toString).toList();
  }
}
