package com.agentlab.research.infrastructure.engine;

import com.agentlab.platform.tool.ToolError;
import com.agentlab.research.domain.report.ReportValidator;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import tools.jackson.databind.json.JsonMapper;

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

  static final String FIX =
      "Call final_answer again with the problems fixed: cite only source numbers that tool results"
          + " returned, or give only notAnswerable naming the part the sources cannot answer.";
  static final String UNREADABLE = "The final_answer arguments could not be read";

  private static final JsonMapper JSON = JsonMapper.builder().build();

  private final ToolCallingManager delegate;
  private final ReportValidator validator;

  static String error(String message, String fix) {
    return JSON.writeValueAsString(
        ToolError.of(ResearchToolErrors.INVALID_FINAL_ANSWER, message, fix));
  }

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
    var run = ResearchRunContext.from(prompt).orElse(null);
    if (run == null || !answeredFinally(result.conversationHistory())) {
      return result;
    }
    var problems =
        run.finalAnswer()
            .map(answer -> validator.validate(answer, run.sources().all()).problems())
            .orElse(List.of(UNREADABLE));
    if (problems.isEmpty() || !run.startRepair()) {
      return result;
    }
    log.info("run {} final answer invalid, repairing: {}", run.id(), problems);
    return ToolExecutionResult.builder()
        .conversationHistory(
            withFinalAnswerResult(
                result.conversationHistory(), error(String.join("; ", problems), FIX)))
        .returnDirect(false)
        .build();
  }

  private static boolean answeredFinally(List<Message> history) {
    return !history.isEmpty()
        && history.getLast() instanceof ToolResponseMessage responses
        && responses.getResponses().stream()
            .anyMatch(response -> FinalAnswerTool.NAME.equals(response.name()));
  }

  private static List<Message> withFinalAnswerResult(List<Message> history, String error) {
    var messages = new ArrayList<>(history);
    var toolResponses = (ToolResponseMessage) messages.getLast();
    var responses =
        toolResponses.getResponses().stream()
            .map(response ->
                FinalAnswerTool.NAME.equals(response.name())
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
