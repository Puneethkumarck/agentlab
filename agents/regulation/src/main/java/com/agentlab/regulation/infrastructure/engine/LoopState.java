package com.agentlab.regulation.infrastructure.engine;

import com.agentlab.regulation.domain.answer.AnswerRun;

import java.util.ArrayList;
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
  private static final String PROGRESS = "progress";
  private static final String LATE_REPLY = "late-reply";
  private static final String OUTCOME = "outcome";
  private static final String NONE = "";

  private LoopState(Map<String, Object> data) {
    super(data);
  }

  static StateSerializer<LoopState> serializer() {
    var serializer = new SpringAIStateSerializer<>(LoopState::new);
    serializer.mapper().unregister(AssistantMessage.class);
    serializer.mapper().register(AssistantMessage.class, new WholeAssistantMessageSerializer());
    return serializer;
  }

  static Map<String, Object> goingOn(List<Message> messages, RunProgress progress) {
    return values(messages, progress, List.of(), NONE);
  }

  static Map<String, Object> outOfTime(
      List<Message> messages, RunProgress progress, LateReply reply) {
    return values(messages, progress, reply.toSave(), NONE);
  }

  static Map<String, Object> ended(
      List<Message> messages, RunProgress progress, AnswerRun outcome) {
    return values(messages, progress, List.of(), RunJson.write(outcome));
  }

  private static Map<String, Object> values(
      List<Message> messages, RunProgress progress, List<Object> lateReply, String outcome) {
    return Map.of(
        MESSAGES,
        new ArrayList<>(messages),
        PROGRESS,
        RunJson.write(progress),
        LATE_REPLY,
        new ArrayList<>(lateReply),
        OUTCOME,
        outcome);
  }

  List<Message> messages() {
    return this.<List<Message>>value(MESSAGES).orElse(List.of());
  }

  RunProgress progress() {
    return RunJson.progress(this.<String>value(PROGRESS).orElseThrow());
  }

  Optional<LateReply> lateReply() {
    return LateReply.read(this.<List<?>>value(LATE_REPLY).orElse(List.of()));
  }

  Optional<AnswerRun> outcome() {
    return this.<String>value(OUTCOME).filter(json -> !json.equals(NONE)).map(RunJson::outcome);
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
