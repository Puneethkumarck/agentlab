package com.agentlab.platform.test.recording;

import static lombok.AccessLevel.PRIVATE;

import lombok.NoArgsConstructor;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

@NoArgsConstructor(access = PRIVATE)
public final class RecordingFixtures {

  private static final JsonMapper JSON = JsonMapper.builder().build();

  public static JsonNode reply(String body) {
    return JSON.readTree(body);
  }
}
