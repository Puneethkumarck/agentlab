package com.agentlab.regulation.infrastructure.engine;

import java.util.List;
import java.util.Map;

import org.bsc.langgraph4j.serializer.StateSerializer;
import org.bsc.langgraph4j.spring.ai.serializer.std.SpringAIStateSerializer;
import org.bsc.langgraph4j.state.AgentState;
import org.springframework.ai.chat.messages.Message;

final class LoopState extends AgentState {

  static final String MESSAGES = "messages";

  private LoopState(Map<String, Object> data) {
    super(data);
  }

  static StateSerializer<LoopState> serializer() {
    return new SpringAIStateSerializer<>(LoopState::new);
  }

  List<Message> messages() {
    return this.<List<Message>>value(MESSAGES).orElse(List.of());
  }
}
