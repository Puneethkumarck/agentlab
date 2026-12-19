package com.agentlab.platform.test.recording;

import static lombok.AccessLevel.PRIVATE;

import com.agentlab.platform.test.wiremock.AnthropicStubs;

import lombok.NoArgsConstructor;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.time.LocalDate;
import java.util.List;
import java.util.stream.IntStream;

@NoArgsConstructor(access = PRIVATE)
public final class RecordingFixtures {

  public static final StageRequest ITEM_1 = new StageRequest("relevance", "items=1");
  public static final StageRequest ITEM_2 = new StageRequest("relevance", "items=2");

  private static final JsonMapper JSON = JsonMapper.builder().build();

  public static ModelRecording votes(StageRequest... requests) {
    return ModelRecording.of(
        "votes",
        "Which items are in scope?",
        LocalDate.parse("2026-12-19"),
        List.of(requests),
        IntStream.rangeClosed(1, requests.length)
            .mapToObj(number -> reply(AnthropicStubs.endTurn("reply " + number)))
            .toList());
  }

  public static JsonNode reply(String body) {
    return JSON.readTree(body);
  }
}
