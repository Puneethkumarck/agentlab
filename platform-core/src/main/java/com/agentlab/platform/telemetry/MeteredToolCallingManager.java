package com.agentlab.platform.telemetry;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;

import java.util.List;

import org.springframework.ai.chat.messages.ToolResponseMessage;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.model.tool.ToolCallDecisions;
import org.springframework.ai.model.tool.ToolCallingChatOptions;
import org.springframework.ai.model.tool.ToolCallingManager;
import org.springframework.ai.model.tool.ToolExecutionResult;
import org.springframework.ai.tool.definition.ToolDefinition;

public class MeteredToolCallingManager implements ToolCallingManager {

  private final ToolCallingManager delegate;
  private final String agent;
  private final MeterRegistry meters;

  public MeteredToolCallingManager(
      ToolCallingManager delegate, String agent, MeterRegistry meters) {
    this.delegate = delegate;
    this.agent = agent;
    this.meters = meters;
  }

  @Override
  public List<ToolDefinition> resolveToolDefinitions(ToolCallingChatOptions chatOptions) {
    return delegate.resolveToolDefinitions(chatOptions);
  }

  @Override
  public ToolExecutionResult executeToolCalls(Prompt prompt, ChatResponse chatResponse) {
    return counted(delegate.executeToolCalls(prompt, chatResponse));
  }

  @Override
  public ToolExecutionResult executeToolCalls(
      Prompt prompt, ChatResponse chatResponse, ToolCallDecisions decisions) {
    return counted(delegate.executeToolCalls(prompt, chatResponse, decisions));
  }

  private ToolExecutionResult counted(ToolExecutionResult result) {
    var history = result.conversationHistory();
    if (!history.isEmpty() && history.getLast() instanceof ToolResponseMessage last) {
      last.getResponses()
          .forEach(response ->
              Counter.builder("agentlab.tool.calls")
                  .description("Tool results sent to the model, by tool and result")
                  .tags(
                      "agent",
                      agent,
                      "tool",
                      ToolResults.isUnknownTool(response.responseData())
                          ? ToolResults.UNKNOWN
                          : response.name(),
                      "result",
                      ToolResults.isError(response.responseData()) ? "error" : "success")
                  .register(meters)
                  .increment());
    }
    return result;
  }
}
