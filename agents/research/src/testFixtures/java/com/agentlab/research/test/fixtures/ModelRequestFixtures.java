package com.agentlab.research.test.fixtures;

import static lombok.AccessLevel.PRIVATE;

import com.agentlab.platform.test.model.ScriptedChatModel;
import com.agentlab.platform.tool.ToolError;

import lombok.NoArgsConstructor;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ObjectNode;

import java.util.List;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import java.util.stream.StreamSupport;

import org.springframework.ai.chat.messages.ToolResponseMessage;

@NoArgsConstructor(access = PRIVATE)
public final class ModelRequestFixtures {

  private static final JsonMapper JSON = JsonMapper.builder().build();
  private static final String MARK = "cache_control";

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

  public static List<JsonNode> conversation(JsonNode request) {
    return request
        .get("messages")
        .valueStream()
        .map(ModelRequestFixtures::unmarkedMessage)
        .toList();
  }

  public static List<String> marks(JsonNode request) {
    var messages = request.get("messages");
    var tools =
        request
            .get("tools")
            .valueStream()
            .filter(ModelRequestFixtures::ephemeral)
            .map(tool -> "tool " + tool.get("name").asString());
    var system =
        request
            .get("system")
            .valueStream()
            .filter(ModelRequestFixtures::ephemeral)
            .map(block -> "system");
    var conversation =
        IntStream.range(0, messages.size())
            .boxed()
            .flatMap(index ->
                blocks(messages.get(index))
                    .filter(ModelRequestFixtures::ephemeral)
                    .map(block ->
                        block.has("tool_use_id")
                            ? "tool_result " + block.get("tool_use_id").asString()
                            : "message " + index));
    return Stream.of(tools, system, conversation).flatMap(marks -> marks).toList();
  }

  public static boolean ephemeral(JsonNode block) {
    return "ephemeral".equals(block.path(MARK).path("type").asString(""));
  }

  public static <T> T toolResultSentTo(ScriptedChatModel model, int prompt, Class<T> type) {
    var messages = model.prompts().get(prompt).getInstructions();
    var response = (ToolResponseMessage) messages.getLast();
    return JSON.readValue(response.getResponses().getFirst().responseData(), type);
  }

  private static Stream<JsonNode> blocks(JsonNode message) {
    var content = message.get("content");
    return content.isString() ? Stream.of(content) : content.valueStream();
  }

  private static JsonNode unmarkedMessage(JsonNode message) {
    var copy = (ObjectNode) message.deepCopy();
    var content = copy.putArray("content");
    blocks(message).map(ModelRequestFixtures::unmarked).forEach(content::add);
    return copy;
  }

  private static JsonNode unmarked(JsonNode block) {
    if (block.isString()) {
      return JSON.createObjectNode().put("type", "text").put("text", block.asString());
    }
    var copy = (ObjectNode) block.deepCopy();
    copy.remove(MARK);
    return copy;
  }
}
