package com.agentlab.regulation.infrastructure.engine;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.bsc.langgraph4j.serializer.StateSerializer;
import org.bsc.langgraph4j.spring.ai.serializer.std.SpringAIStateSerializer;
import org.bsc.langgraph4j.state.AgentState;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.Message;

final class LoopState extends AgentState {

  static final String MESSAGES = "messages";
  static final String OVER = "over";

  private LoopState(Map<String, Object> data) {
    super(data);
  }

  static StateSerializer<LoopState> serializer() {
    var serializer = new SpringAIStateSerializer<>(LoopState::new);
    serializer.mapper().unregister(AssistantMessage.class);
    serializer.mapper().register(AssistantMessage.class, new WholeAssistantMessageSerializer());
    return serializer;
  }

  static Map<String, Object> startingWith(List<Message> messages) {
    return Map.of(MESSAGES, messages, OVER, false);
  }

  List<Message> messages() {
    return this.<List<Message>>value(MESSAGES).orElse(List.of());
  }

  boolean isOver() {
    return this.<Boolean>value(OVER).orElse(false);
  }

  Optional<AssistantMessage> askedLookups() {
    var messages = messages();
    return !messages.isEmpty()
            && messages.getLast() instanceof AssistantMessage reply
            && reply.hasToolCalls()
        ? Optional.of(reply)
        : Optional.empty();
  }
}
