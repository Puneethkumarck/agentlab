package com.agentlab.platform.telemetry;

import static lombok.AccessLevel.PRIVATE;

import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;
import java.util.function.UnaryOperator;

import org.jspecify.annotations.Nullable;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.ToolResponseMessage;
import org.springframework.ai.chat.messages.ToolResponseMessage.ToolResponse;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.model.tool.ToolCallDecisions;
import org.springframework.ai.model.tool.ToolCallingChatOptions;
import org.springframework.ai.model.tool.ToolCallingManager;
import org.springframework.ai.model.tool.ToolExecutionResult;
import org.springframework.ai.tool.definition.ToolDefinition;

@NoArgsConstructor(access = PRIVATE)
public final class ToolCallingFixtures {

  public static final String REJECTED =
      "{\"code\":\"AGL-RES-0108\",\"message\":\"cite a fetched source\"}";

  public static ToolCallingManager returning(ToolResponse... responses) {
    return responses.length == 0
        ? returning(List.of(new AssistantMessage("done")), false)
        : returning(List.of(new AssistantMessage("calling")), false, responses);
  }

  public static ToolCallingManager returning(
      List<Message> before, boolean returnDirect, ToolResponse... responses) {
    var result = result(before, returnDirect, responses);
    return mapping(null, ignored -> result);
  }

  public static ToolExecutionResult result(
      List<Message> before, boolean returnDirect, ToolResponse... responses) {
    List<Message> history = new ArrayList<>(before);
    if (responses.length > 0) {
      history.add(ToolResponseMessage.builder().responses(List.of(responses)).build());
    }
    return ToolExecutionResult.builder()
        .conversationHistory(List.copyOf(history))
        .returnDirect(returnDirect)
        .build();
  }

  public static ToolCallingManagerDecorator recording(
      String name, List<String> applied, @Nullable String replacement) {
    return delegate ->
        mapping(
            delegate,
            result -> {
              applied.add(name);
              return replacement == null ? result : replaced(result, replacement);
            });
  }

  public static String lastResponse(ToolExecutionResult result) {
    var last = (ToolResponseMessage) result.conversationHistory().getLast();
    return last.getResponses().getFirst().responseData();
  }

  private static ToolExecutionResult replaced(ToolExecutionResult result, String replacement) {
    var last = (ToolResponseMessage) result.conversationHistory().getLast();
    List<Message> history = new ArrayList<>(result.conversationHistory());
    history.set(
        history.size() - 1,
        ToolResponseMessage.builder()
            .responses(
                last.getResponses().stream()
                    .map(response -> new ToolResponse(response.id(), response.name(), replacement))
                    .toList())
            .build());
    return ToolExecutionResult.builder().conversationHistory(history).build();
  }

  private static ToolCallingManager mapping(
      @Nullable ToolCallingManager delegate, UnaryOperator<ToolExecutionResult> after) {
    return new ToolCallingManager() {
      @Override
      public List<ToolDefinition> resolveToolDefinitions(ToolCallingChatOptions options) {
        return delegate == null ? List.of() : delegate.resolveToolDefinitions(options);
      }

      @Override
      public ToolExecutionResult executeToolCalls(Prompt prompt, ChatResponse response) {
        return after.apply(
            delegate == null ? empty() : delegate.executeToolCalls(prompt, response));
      }

      @Override
      public ToolExecutionResult executeToolCalls(
          Prompt prompt, ChatResponse response, ToolCallDecisions decisions) {
        return after.apply(
            delegate == null ? empty() : delegate.executeToolCalls(prompt, response, decisions));
      }
    };
  }

  private static ToolExecutionResult empty() {
    return ToolExecutionResult.builder().conversationHistory(List.of()).build();
  }
}
