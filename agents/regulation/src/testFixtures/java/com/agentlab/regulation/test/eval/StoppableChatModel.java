package com.agentlab.regulation.test.eval;

import com.agentlab.platform.eval.test.support.RecordingChatModel;

import lombok.RequiredArgsConstructor;
import reactor.core.publisher.Flux;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.ToolResponseMessage;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.prompt.ChatOptions;
import org.springframework.ai.chat.prompt.Prompt;

@RequiredArgsConstructor
final class StoppableChatModel implements ChatModel {

  private final RecordingChatModel delegate;
  private final List<List<Message>> requests = new CopyOnWriteArrayList<>();
  private volatile boolean stopsAtReasoning;

  static final class StoppedOnPurpose extends IllegalStateException {

    private StoppedOnPurpose() {
      super("Stopped on purpose, before a request with reasoning was sent");
    }
  }

  void stopAtReasoning() {
    stopsAtReasoning = true;
  }

  List<List<Message>> requests() {
    return List.copyOf(requests);
  }

  RecordingChatModel.Recording recording() {
    return delegate.recording();
  }

  static long reasoningParts(List<Message> request) {
    return request.stream()
        .filter(AssistantMessage.class::isInstance)
        .map(AssistantMessage.class::cast)
        .mapToLong(message -> message.getReasoning().size())
        .sum();
  }

  static List<Object> sent(List<Message> request) {
    return request.stream()
        .map(message ->
            switch (message) {
              case AssistantMessage reply -> reply.getParts();
              case ToolResponseMessage results -> results.getResponses();
              default -> message.getMessageType() + ": " + message.getText();
            })
        .toList();
  }

  @Override
  public ChatResponse call(Prompt prompt) {
    var request = List.copyOf(prompt.getInstructions());
    requests.add(request);
    if (stopsAtReasoning && reasoningParts(request) > 0) {
      throw new StoppedOnPurpose();
    }
    return delegate.call(prompt);
  }

  @Override
  public Flux<ChatResponse> stream(Prompt prompt) {
    return delegate.stream(prompt);
  }

  @Override
  public ChatOptions getOptions() {
    return delegate.getOptions();
  }
}
