package com.agentlab.regulation.infrastructure.engine;

import com.agentlab.regulation.domain.answer.AnswerRun;
import com.agentlab.regulation.infrastructure.db.run.OutcomeJson;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.bsc.langgraph4j.serializer.StateSerializer;
import org.bsc.langgraph4j.spring.ai.serializer.std.SpringAIStateSerializer;
import org.bsc.langgraph4j.state.AgentState;
import org.jspecify.annotations.Nullable;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.Message;

final class LoopState extends AgentState {

  static final String MESSAGES = "messages";
  private static final String PROGRESS = "progress";
  static final String LATE_REPLY = "late-reply";
  private static final String OUTCOME = "outcome";
  private static final String CHANGED = "changed-result";
  private static final String NONE = "";

  private LoopState(Map<String, Object> data) {
    super(data);
  }

  static StateSerializer<LoopState> serializer() {
    var serializer = new SpringAIStateSerializer<>(LoopState::new);
    serializer.mapper().unregister(AssistantMessage.class);
    var messages = new WholeAssistantMessageSerializer();
    serializer.mapper().register(AssistantMessage.class, messages);
    serializer.mapper().register(LateReply.class, new LateReplySerializer(messages));
    return serializer;
  }

  static Map<String, Object> goingOn(List<Message> messages, RunProgress progress) {
    return values(messages, progress, List.of(), NONE);
  }

  static Map<String, Object> outOfTime(
      List<Message> messages, RunProgress progress, LateReply reply) {
    return values(messages, progress, List.of(reply), NONE);
  }

  static Map<String, Object> ended(
      List<Message> messages, RunProgress progress, AnswerRun outcome) {
    return values(messages, progress, List.of(), OutcomeJson.write(outcome));
  }

  static Map<String, Object> branched(
      Map<String, Object> saved, RunProgress progress, @Nullable ChangedResult changed) {
    var state = new HashMap<>(saved);
    state.put(PROGRESS, RunJson.write(progress));
    state.put(CHANGED, changed == null ? NONE : RunJson.write(changed));
    return state;
  }

  private static Map<String, Object> values(
      List<Message> messages, RunProgress progress, List<LateReply> lateReply, String outcome) {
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

  @Nullable LateReply lateReply() {
    return this.<List<LateReply>>value(LATE_REPLY).orElse(List.of()).stream()
        .findFirst()
        .orElse(null);
  }

  Optional<AnswerRun> outcome() {
    return this.<String>value(OUTCOME).filter(json -> !json.equals(NONE)).map(OutcomeJson::read);
  }

  Optional<ChangedResult> changedResult() {
    return this.<String>value(CHANGED)
        .filter(json -> !json.equals(NONE))
        .map(RunJson::changedResult);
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
