package com.agentlab.platform.answer;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.util.ArrayList;
import java.util.List;

import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.ToolResponseMessage;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.model.tool.ToolCallDecisions;
import org.springframework.ai.model.tool.ToolCallingChatOptions;
import org.springframework.ai.model.tool.ToolCallingManager;
import org.springframework.ai.model.tool.ToolExecutionResult;
import org.springframework.ai.tool.definition.ToolDefinition;

@Slf4j
@RequiredArgsConstructor
public class RepairingToolCallingManager implements ToolCallingManager {

  private final ToolCallingManager delegate;
  private final FinalAnswerErrors errors;

  @Override
  public List<ToolDefinition> resolveToolDefinitions(ToolCallingChatOptions chatOptions) {
    return delegate.resolveToolDefinitions(chatOptions);
  }

  @Override
  public ToolExecutionResult executeToolCalls(Prompt prompt, ChatResponse chatResponse) {
    return repairIfInvalid(prompt, delegate.executeToolCalls(prompt, chatResponse));
  }

  @Override
  public ToolExecutionResult executeToolCalls(
      Prompt prompt, ChatResponse chatResponse, ToolCallDecisions decisions) {
    return repairIfInvalid(prompt, delegate.executeToolCalls(prompt, chatResponse, decisions));
  }

  private ToolExecutionResult repairIfInvalid(Prompt prompt, ToolExecutionResult result) {
    var answer = RunAnswer.from(prompt).orElse(null);
    if (answer == null || !answeredFinally(result.conversationHistory())) {
      return result;
    }
    var problems = answer.problems();
    if (problems.isEmpty() || !answer.startRepair()) {
      return result;
    }
    log.info("run {} final answer invalid, repairing problems={}", answer.runId(), problems.size());
    return ToolExecutionResult.builder()
        .conversationHistory(
            withFinalAnswerResult(result.conversationHistory(), errors.invalid(problems)))
        .returnDirect(false)
        .build();
  }

  private static boolean answeredFinally(List<Message> history) {
    return !history.isEmpty()
        && history.getLast() instanceof ToolResponseMessage responses
        && responses.getResponses().stream()
            .anyMatch(response -> FinalAnswerCallback.NAME.equals(response.name()));
  }

  private static List<Message> withFinalAnswerResult(List<Message> history, String error) {
    var messages = new ArrayList<>(history);
    var toolResponses = (ToolResponseMessage) messages.getLast();
    var responses =
        toolResponses.getResponses().stream()
            .map(response ->
                FinalAnswerCallback.NAME.equals(response.name())
                    ? new ToolResponseMessage.ToolResponse(response.id(), response.name(), error)
                    : response)
            .toList();
    messages.set(
        messages.size() - 1,
        ToolResponseMessage.builder()
            .responses(responses)
            .metadata(toolResponses.getMetadata())
            .build());
    return messages;
  }
}
