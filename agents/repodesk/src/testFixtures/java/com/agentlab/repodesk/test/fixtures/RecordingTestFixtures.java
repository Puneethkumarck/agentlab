package com.agentlab.repodesk.test.fixtures;

import static com.agentlab.repodesk.test.fixtures.ModelReplyFixtures.answers;
import static com.agentlab.repodesk.test.fixtures.SlackEventFixtures.CHANNEL;
import static com.agentlab.repodesk.test.fixtures.SlackEventFixtures.MESSAGE;
import static lombok.AccessLevel.PRIVATE;

import com.agentlab.repodesk.test.recording.RecordedRun;
import com.agentlab.repodesk.test.slack.SlackAction;

import lombok.NoArgsConstructor;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.util.List;

@NoArgsConstructor(access = PRIVATE)
public final class RecordingTestFixtures {

  public static final String OPUS = "claude-opus-5-5";
  public static final String JEV = "jev-1.16.0";

  private static final JsonMapper JSON = JsonMapper.builder().build();

  public static RecordedRun answered(String reply) {
    return new RecordedRun(List.of(replied(reply)), List.of(finalAnswer()), List.of());
  }

  public static SlackAction replied(String text) {
    return SlackAction.replied(CHANNEL, MESSAGE, text);
  }

  public static JsonNode finalAnswer() {
    return JSON.readTree(answers("At most 40.", "`MAX_ITEMS` sets it.", 1));
  }

  public static JsonNode decision(String option) {
    return JSON.readTree(
        """
        {"model":"jev-1.16.0","answers":{"action":{"type":"choice","choice":"%s"}}}
        """
            .formatted(option));
  }
}
