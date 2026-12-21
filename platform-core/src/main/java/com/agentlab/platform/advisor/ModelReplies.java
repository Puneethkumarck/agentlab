package com.agentlab.platform.advisor;

import static lombok.AccessLevel.PRIVATE;

import com.agentlab.platform.run.Step;
import com.agentlab.platform.run.TokenUsage;
import com.agentlab.platform.run.ToolCallRequest;

import lombok.NoArgsConstructor;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.MapperFeature;
import tools.jackson.databind.SerializationFeature;
import tools.jackson.databind.json.JsonMapper;

import java.util.Optional;
import java.util.stream.Collectors;

import org.jspecify.annotations.Nullable;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.metadata.FinishReasonCategory;
import org.springframework.ai.chat.metadata.Usage;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.model.Generation;
import org.springframework.ai.chat.prompt.ChatOptions;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.util.StringUtils;

@NoArgsConstructor(access = PRIVATE)
public final class ModelReplies {

  public static final String ANSWERED_BY = "agentlab-answered-by";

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

  public static TokenUsage usage(@Nullable ChatResponse reply) {
    if (reply == null) {
      return TokenUsage.NONE;
    }
    Usage usage = reply.getMetadata().getUsage();
    var cacheRead = orZero(usage.getCacheReadInputTokens());
    var cacheWrite = orZero(usage.getCacheWriteInputTokens());
    var prompt = usage.getPromptTokens() == null ? 0L : usage.getPromptTokens().longValue();
    var output = usage.getCompletionTokens() == null ? 0L : usage.getCompletionTokens().longValue();
    return new TokenUsage(
        Math.max(prompt - cacheRead - cacheWrite, 0), output, cacheRead, cacheWrite);
  }

  public static Optional<String> model(@Nullable Prompt prompt, @Nullable ChatResponse reply) {
    return Optional.ofNullable(prompt)
        .map(Prompt::getOptions)
        .map(ChatOptions::getModel)
        .filter(StringUtils::hasText)
        .or(() ->
            Optional.ofNullable(reply)
                .map(response -> response.getMetadata().getModel())
                .filter(StringUtils::hasText));
  }

  public static boolean refused(@Nullable ChatResponse reply) {
    return reply != null
        && reply.getResults().stream()
            .anyMatch(
                generation -> REFUSAL.equalsIgnoreCase(generation.getMetadata().getFinishReason()));
  }

  public static boolean cutOff(@Nullable ChatResponse reply) {
    return reply != null
        && reply.getResults().stream()
            .anyMatch(generation ->
                generation.getMetadata().getFinishReasonCategory()
                    == FinishReasonCategory.TRUNCATED);
  }

  public static Optional<AssistantMessage> output(@Nullable ChatResponse reply) {
    if (reply == null) {
      return Optional.empty();
    }
    return reply.getResults().stream()
        .findFirst()
        .map(Generation::getOutput)
        .filter(message -> message.hasToolCalls() || StringUtils.hasText(message.getText()));
  }

  private static long orZero(@Nullable Long tokens) {
    return tokens == null ? 0 : tokens;
  }

  private static String canonical(String arguments) {
    try {
      return CANONICAL.writeValueAsString(CANONICAL.readValue(arguments, Object.class));
    } catch (JacksonException notJson) {
      return arguments;
    }
  }
}
