package com.agentlab.research.test.fixtures;

import static lombok.AccessLevel.PRIVATE;

import com.agentlab.platform.tool.ToolError;

import lombok.NoArgsConstructor;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.util.List;
import java.util.stream.StreamSupport;

@NoArgsConstructor(access = PRIVATE)
public final class ModelRequestFixtures {

  private static final JsonMapper JSON = JsonMapper.builder().build();

  public static ToolError reminder(JsonNode messages) {
    var content = messages.get(messages.size() - 1).get("content");
    var text = content.isString() ? content.asString() : content.get(0).get("text").asString();
    return JSON.readValue(text, ToolError.class);
  }

  public static List<String> contentTypes(JsonNode request) {
    return StreamSupport.stream(request.get("messages").spliterator(), false)
        .flatMap(message -> message.get("content").valueStream())
        .map(block -> block.path("type").asString())
        .toList();
  }

  public static boolean ephemeral(JsonNode block) {
    return "ephemeral".equals(block.path("cache_control").path("type").asString(""));
  }
}
