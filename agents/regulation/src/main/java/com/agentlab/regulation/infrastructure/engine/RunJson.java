package com.agentlab.regulation.infrastructure.engine;

import static lombok.AccessLevel.PRIVATE;

import com.agentlab.platform.run.SavedLoop;

import lombok.NoArgsConstructor;
import tools.jackson.databind.annotation.JsonDeserialize;
import tools.jackson.databind.annotation.JsonSerialize;
import tools.jackson.databind.json.JsonMapper;

import java.util.List;

import org.springframework.ai.chat.messages.part.MessagePart;

@NoArgsConstructor(access = PRIVATE)
final class RunJson {

  private static final JsonMapper JSON =
      JsonMapper.builder().addMixIn(SavedLoop.class, ThinkingInParts.class).build();

  private interface ThinkingInParts {

    @JsonSerialize(contentAs = MessagePart.class)
    @JsonDeserialize(contentAs = MessagePart.class)
    List<?> fallbackThinking();
  }

  static String write(RunProgress progress) {
    return JSON.writeValueAsString(progress);
  }

  static String write(ChangedResult changed) {
    return JSON.writeValueAsString(changed);
  }

  static ChangedResult changedResult(String json) {
    return JSON.readValue(json, ChangedResult.class);
  }

  static RunProgress progress(String json) {
    return JSON.readValue(json, RunProgress.class);
  }
}
