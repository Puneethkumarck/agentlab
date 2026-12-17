package com.agentlab.research.test.eval;

import com.agentlab.platform.eval.ToolCall;
import com.agentlab.platform.run.ModelPrices;
import com.agentlab.platform.run.TokenUsage;

import reactor.core.publisher.Flux;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Supplier;

import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.ToolResponseMessage;
import org.springframework.ai.chat.metadata.Usage;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.model.Generation;
import org.springframework.ai.chat.prompt.ChatOptions;
import org.springframework.ai.chat.prompt.Prompt;

public final class RecordingChatModel implements ChatModel {

  private static final JsonMapper JSON = JsonMapper.builder().build();
  private static final String FINAL_ANSWER = "final_answer";
  private static final String UNPARSED = "unparsed";

  private final ChatModel delegate;
  private final Supplier<ModelPrices> prices;
  private final List<ToolCall> toolCalls = new ArrayList<>();
  private final Set<ToolResponseMessage.ToolResponse> toolResults = new LinkedHashSet<>();
  private TokenUsage usage = TokenUsage.NONE;
  private BigDecimal cost = BigDecimal.ZERO;

  public RecordingChatModel(ChatModel delegate, Supplier<ModelPrices> prices) {
    this.delegate = delegate;
    this.prices = prices;
  }

  public synchronized void reset() {
    toolCalls.clear();
    toolResults.clear();
    usage = TokenUsage.NONE;
    cost = BigDecimal.ZERO;
  }

  public synchronized Recording recording() {
    return new Recording(
        List.copyOf(toolCalls),
        toolResults.stream().map(ToolResponseMessage.ToolResponse::responseData).toList(),
        usage,
        cost);
  }

  @Override
  public ChatResponse call(Prompt prompt) {
    recordToolResults(prompt);
    var response = delegate.call(prompt);
    record(prompt, response);
    return response;
  }

  @Override
  public Flux<ChatResponse> stream(Prompt prompt) {
    return delegate.stream(prompt);
  }

  @Override
  public ChatOptions getOptions() {
    return delegate.getOptions();
  }

  private synchronized void recordToolResults(Prompt prompt) {
    prompt.getInstructions().stream()
        .filter(ToolResponseMessage.class::isInstance)
        .map(ToolResponseMessage.class::cast)
        .flatMap(message -> message.getResponses().stream())
        .filter(response -> !FINAL_ANSWER.equals(response.name()))
        .forEach(toolResults::add);
  }

  private synchronized void record(Prompt prompt, ChatResponse response) {
    var callUsage = tokens(response.getMetadata().getUsage());
    usage = usage.plus(callUsage);
    cost = cost.add(prices.get().of(model(prompt, response)).cost(callUsage));
    response.getResults().stream()
        .map(Generation::getOutput)
        .flatMap(message -> message.getToolCalls().stream())
        .filter(call -> !FINAL_ANSWER.equals(call.name()))
        .map(RecordingChatModel::toolCall)
        .forEach(toolCalls::add);
  }

  private static String model(Prompt prompt, ChatResponse response) {
    return Optional.ofNullable(prompt.getOptions())
        .map(ChatOptions::getModel)
        .orElseGet(() -> response.getMetadata().getModel());
  }

  private static TokenUsage tokens(Usage usage) {
    var cacheRead = orZero(usage.getCacheReadInputTokens());
    var cacheWrite = orZero(usage.getCacheWriteInputTokens());
    var prompt = usage.getPromptTokens() == null ? 0L : usage.getPromptTokens().longValue();
    var output = usage.getCompletionTokens() == null ? 0L : usage.getCompletionTokens().longValue();
    return new TokenUsage(
        Math.max(prompt - cacheRead - cacheWrite, 0), output, cacheRead, cacheWrite);
  }

  private static long orZero(Long tokens) {
    return tokens == null ? 0 : tokens;
  }

  private static ToolCall toolCall(AssistantMessage.ToolCall call) {
    var arguments = new LinkedHashMap<String, String>();
    JsonNode input;
    try {
      input = JSON.readTree(call.arguments());
    } catch (JacksonException e) {
      return new ToolCall(call.name(), Map.of(UNPARSED, call.arguments()));
    }
    input
        .properties()
        .forEach(entry ->
            arguments.put(
                entry.getKey(),
                entry.getValue().isString()
                    ? entry.getValue().asString()
                    : entry.getValue().toString()));
    return new ToolCall(call.name(), arguments);
  }

  public record Recording(
      List<ToolCall> toolCalls, List<String> toolResults, TokenUsage usage, BigDecimal cost) {}
}
