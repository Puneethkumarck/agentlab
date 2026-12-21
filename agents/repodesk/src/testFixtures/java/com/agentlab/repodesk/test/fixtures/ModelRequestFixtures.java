package com.agentlab.repodesk.test.fixtures;

import static lombok.AccessLevel.PRIVATE;

import lombok.NoArgsConstructor;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.node.ObjectNode;

import java.util.List;
import java.util.stream.Stream;

@NoArgsConstructor(access = PRIVATE)
public final class ModelRequestFixtures {

  private static final String MARK = "cache_control";

  public static List<String> conversation(JsonNode request) {
    return request
        .get("messages")
        .valueStream()
        .flatMap(message ->
            blocks(message.get("content"))
                .map(block -> message.get("role").asString() + " " + unmarked(block)))
        .toList();
  }

  public static List<String> marked(JsonNode request) {
    var tools = request.get("tools").valueStream().filter(ModelRequestFixtures::isMarked);
    var system = request.get("system").valueStream().filter(ModelRequestFixtures::isMarked);
    var messages =
        request
            .get("messages")
            .valueStream()
            .flatMap(message -> blocks(message.get("content")))
            .filter(ModelRequestFixtures::isMarked);
    return Stream.of(
            tools.map(tool -> "tool"),
            system.map(text -> "system"),
            messages.map(block -> block.get("type").asString()))
        .flatMap(marks -> marks)
        .toList();
  }

  public static List<String> toolResults(JsonNode request) {
    return toolResultBlocks(request).map(block -> block.get("tool_use_id").asString()).toList();
  }

  public static List<String> markedToolResults(JsonNode request) {
    return toolResultBlocks(request)
        .filter(ModelRequestFixtures::isMarked)
        .map(block -> block.get("tool_use_id").asString())
        .toList();
  }

  private static Stream<JsonNode> toolResultBlocks(JsonNode request) {
    return request
        .get("messages")
        .valueStream()
        .flatMap(message -> blocks(message.get("content")))
        .filter(block -> "tool_result".equals(block.path("type").asString("")));
  }

  private static Stream<JsonNode> blocks(JsonNode content) {
    return content.isString() ? Stream.of(content) : content.valueStream();
  }

  private static String unmarked(JsonNode block) {
    if (block.isString()) {
      return block.asString();
    }
    var copy = (ObjectNode) block.deepCopy();
    copy.remove(MARK);
    return "text".equals(copy.get("type").asString())
        ? copy.get("text").asString()
        : copy.toString();
  }

  private static boolean isMarked(JsonNode block) {
    return block.has(MARK);
  }
}
