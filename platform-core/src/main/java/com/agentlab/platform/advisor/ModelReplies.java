package com.agentlab.platform.advisor;

import static lombok.AccessLevel.PRIVATE;

import com.agentlab.platform.run.Step;
import com.agentlab.platform.run.ToolCallRequest;

import lombok.NoArgsConstructor;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.MapperFeature;
import tools.jackson.databind.SerializationFeature;
import tools.jackson.databind.json.JsonMapper;

import java.util.stream.Collectors;

import org.jspecify.annotations.Nullable;
import org.springframework.ai.chat.model.ChatResponse;

@NoArgsConstructor(access = PRIVATE)
public final class ModelReplies {

  private static final String REFUSAL = "refusal";

  private static final JsonMapper CANONICAL =
      JsonMapper.builder()
          .enable(SerializationFeature.ORDER_MAP_ENTRIES_BY_KEYS)
          .enable(MapperFeature.SORT_PROPERTIES_ALPHABETICALLY)
          .build();

  public static Step step(@Nullable ChatResponse reply) {
    if (reply == null) {
      return Step.of();
    }
    return new Step(
        reply.getResults().stream()
            .flatMap(generation -> generation.getOutput().getToolCalls().stream())
            .map(call -> new ToolCallRequest(call.name(), canonical(call.arguments())))
            .collect(Collectors.toSet()));
  }

  public static long tokens(@Nullable ChatResponse reply) {
    if (reply == null) {
      return 0;
    }
    var total = reply.getMetadata().getUsage().getTotalTokens();
    return total == null ? 0 : total;
  }

  public static boolean refused(@Nullable ChatResponse reply) {
    return reply != null
        && reply.getResults().stream()
            .anyMatch(
                generation -> REFUSAL.equalsIgnoreCase(generation.getMetadata().getFinishReason()));
  }

  private static String canonical(String arguments) {
    try {
      return CANONICAL.writeValueAsString(CANONICAL.readValue(arguments, Object.class));
    } catch (JacksonException notJson) {
      return arguments;
    }
  }
}
