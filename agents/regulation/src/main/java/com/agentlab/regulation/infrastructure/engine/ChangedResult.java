package com.agentlab.regulation.infrastructure.engine;

import com.agentlab.platform.guard.Fence;
import com.agentlab.platform.guard.FencingToolCallingManager;

import java.util.List;
import java.util.stream.Stream;

import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.AssistantMessage.ToolCall;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.ToolResponseMessage;
import org.springframework.ai.chat.messages.ToolResponseMessage.ToolResponse;

record ChangedResult(String callId, String text) {

  boolean isFor(AssistantMessage asked) {
    return asked.getToolCalls().stream().anyMatch(this::isFor);
  }

  AssistantMessage otherLookups(AssistantMessage asked) {
    return AssistantMessage.builder()
        .toolCalls(asked.getToolCalls().stream().filter(call -> !isFor(call)).toList())
        .build();
  }

  List<Message> history(List<Message> before, AssistantMessage asked, List<ToolResponse> others) {
    var responses =
        asked.getToolCalls().stream()
            .flatMap(call ->
                isFor(call)
                    ? Stream.of(new ToolResponse(call.id(), call.name(), fenced(call.name())))
                    : others.stream().filter(other -> other.id().equals(call.id())))
            .toList();
    return Stream.concat(
            before.stream(),
            Stream.of(asked, ToolResponseMessage.builder().responses(responses).build()))
        .toList();
  }

  private boolean isFor(ToolCall call) {
    return call.id().equals(callId);
  }

  private String fenced(String tool) {
    return Fence.wrap(FencingToolCallingManager.TAG, tool, text);
  }
}
