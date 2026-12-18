package com.agentlab.research.test.recording;

import com.agentlab.platform.test.recording.ModelRecording;

import tools.jackson.databind.JsonNode;

import java.util.List;
import java.util.stream.StreamSupport;

import org.jspecify.annotations.Nullable;

/** The final answer a recording's last reply gave: what a replaying business test expects back. */
public record RecordedAnswer(
    @Nullable String answer, List<Integer> citations, @Nullable String notAnswerable) {

  public RecordedAnswer {
    citations = List.copyOf(citations);
  }

  public static RecordedAnswer of(ModelRecording recording) {
    var input =
        StreamSupport.stream(recording.replies().getLast().path("content").spliterator(), false)
            .filter(block -> RecordingCheck.FINAL_ANSWER.equals(block.path("name").asString("")))
            .map(block -> block.path("input"))
            .findFirst()
            .orElseThrow(() ->
                new IllegalArgumentException(
                    "Recording %s: the last reply holds no final_answer"
                        .formatted(recording.scenario())));
    return new RecordedAnswer(
        text(input.path("answer")),
        StreamSupport.stream(input.path("citations").spliterator(), false)
            .map(JsonNode::asInt)
            .toList(),
        text(input.path("notAnswerable")));
  }

  private static @Nullable String text(JsonNode node) {
    return node.isString() ? node.asString() : null;
  }
}
