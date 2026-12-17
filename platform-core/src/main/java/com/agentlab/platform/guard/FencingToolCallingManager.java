package com.agentlab.platform.guard;

import lombok.RequiredArgsConstructor;

import java.util.ArrayList;
import java.util.List;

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

/**
 * Fences every tool result, error results included, as {@code <tool_result name="…">} data before
 * it goes back to the model (AG-P5). Wrap it outermost, so results other decorators substitute are
 * fenced too.
 */
@RequiredArgsConstructor
public class FencingToolCallingManager implements ToolCallingManager {

  public static final String TAG = "tool_result";

  private final ToolCallingManager delegate;

  @Override
  public List<ToolDefinition> resolveToolDefinitions(ToolCallingChatOptions chatOptions) {
    return delegate.resolveToolDefinitions(chatOptions);
  }

  @Override
  public ToolExecutionResult executeToolCalls(Prompt prompt, ChatResponse chatResponse) {
    return fenced(delegate.executeToolCalls(prompt, chatResponse));
  }

  @Override
  public ToolExecutionResult executeToolCalls(
      Prompt prompt, ChatResponse chatResponse, ToolCallDecisions decisions) {
    return fenced(delegate.executeToolCalls(prompt, chatResponse, decisions));
  }

  private static ToolExecutionResult fenced(ToolExecutionResult result) {
    var history = result.conversationHistory();
    if (history.isEmpty() || !(history.getLast() instanceof ToolResponseMessage last)) {
      return result;
    }
    var responses =
        last.getResponses().stream()
            .map(response ->
                new ToolResponse(
                    response.id(),
                    response.name(),
                    Fence.wrap(TAG, response.name(), response.responseData())))
            .toList();
    List<Message> messages = new ArrayList<>(history);
    messages.set(
        messages.size() - 1,
        ToolResponseMessage.builder().responses(responses).metadata(last.getMetadata()).build());
    return ToolExecutionResult.builder()
        .conversationHistory(messages)
        .returnDirect(result.returnDirect())
        .build();
  }
}
