package com.agentlab.newsdesk.test.recording;

import static lombok.AccessLevel.PRIVATE;

import com.agentlab.newsdesk.domain.digest.Category;
import com.agentlab.newsdesk.domain.digest.Topic;

import lombok.NoArgsConstructor;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.util.Arrays;
import java.util.List;
import java.util.stream.Stream;

@NoArgsConstructor(access = PRIVATE)
public final class SchemaReport {

  private static final JsonMapper JSON = JsonMapper.builder().build();
  private static final List<String> CATEGORIES =
      Arrays.stream(Category.values()).map(Enum::name).toList();
  private static final List<String> TOPICS = Arrays.stream(Topic.values()).map(Enum::name).toList();

  public static String of(JsonNode reply, int maxTokens) {
    var usage = reply.path("usage");
    return "stop reason %s, %d of %d output tokens, cache read %d, cache write %d, other letter case: %s"
        .formatted(
            reply.path("stop_reason").asString("none"),
            usage.path("output_tokens").asInt(0),
            maxTokens,
            usage.path("cache_read_input_tokens").asInt(0),
            usage.path("cache_creation_input_tokens").asInt(0),
            otherLetterCase(reply));
  }

  private static List<String> otherLetterCase(JsonNode reply) {
    return reply
        .path("content")
        .valueStream()
        .filter(block -> "text".equals(block.path("type").asString("")))
        .flatMap(block -> storiesIn(block.path("text").asString("")))
        .flatMap(story ->
            Stream.concat(
                differing(Stream.of(story.path("category")), CATEGORIES),
                differing(story.path("topics").valueStream(), TOPICS)))
        .toList();
  }

  private static Stream<JsonNode> storiesIn(String text) {
    try {
      return JSON.readTree(text).path("stories").valueStream();
    } catch (JacksonException notJson) {
      return Stream.empty();
    }
  }

  private static Stream<String> differing(Stream<JsonNode> written, List<String> allowed) {
    return written
        .map(value -> value.asString(""))
        .filter(value ->
            !allowed.contains(value) && allowed.stream().anyMatch(value::equalsIgnoreCase));
  }
}
