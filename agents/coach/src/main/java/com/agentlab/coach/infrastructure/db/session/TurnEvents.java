package com.agentlab.coach.infrastructure.db.session;

import static lombok.AccessLevel.PRIVATE;

import com.agentlab.coach.domain.session.CoachReply;
import com.agentlab.coach.domain.session.LearnerMessage;
import com.agentlab.coach.domain.session.Turn;
import com.agentlab.platform.run.RunId;

import lombok.NoArgsConstructor;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.stream.IntStream;

import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.session.SessionEvent;

@NoArgsConstructor(access = PRIVATE)
final class TurnEvents {

  private static final String NUMBER = "turn";
  private static final String RUN = "runId";
  private static final String MATERIAL = "material";
  private static final String CONCEPTS = "concepts";
  private static final String MISSING_PART = "missingPart";

  static List<SessionEvent> of(UUID session, Turn turn) {
    var about = Map.<String, Object>of(NUMBER, turn.number(), RUN, turn.runId().toString());
    var said = new HashMap<>(about);
    var material = turn.message().material();
    if (material != null) {
      said.put(MATERIAL, material);
    }
    var replied = new HashMap<>(about);
    replied.put(CONCEPTS, turn.reply().concepts());
    var missingPart = turn.reply().missingPart();
    if (missingPart != null) {
      replied.put(MISSING_PART, missingPart);
    }
    return List.of(
        event(session, turn, new UserMessage(turn.message().text()), said),
        event(session, turn, new AssistantMessage(turn.reply().text()), replied));
  }

  static List<Turn> turns(List<SessionEvent> events) {
    var messages =
        events.stream().filter(event -> event.hasMessage() && !event.isSynthetic()).toList();
    return IntStream.range(0, messages.size() / 2)
        .mapToObj(pair -> turn(messages.get(2 * pair), messages.get(2 * pair + 1)))
        .toList();
  }

  private static Turn turn(SessionEvent said, SessionEvent replied) {
    return Turn.builder()
        .number((Integer) said.getMetadata().get(NUMBER))
        .runId(new RunId(UUID.fromString((String) said.getMetadata().get(RUN))))
        .at(said.getTimestamp())
        .message(new LearnerMessage(text(said), (String) said.getMetadata().get(MATERIAL)))
        .reply(
            new CoachReply(
                text(replied), concepts(replied), (String) replied.getMetadata().get(MISSING_PART)))
        .build();
  }

  private static List<String> concepts(SessionEvent replied) {
    return ((List<?>) replied.getMetadata().get(CONCEPTS)).stream().map(String::valueOf).toList();
  }

  private static String text(SessionEvent event) {
    return Objects.requireNonNull(event.getMessage().getText());
  }

  private static SessionEvent event(
      UUID session, Turn turn, Message message, Map<String, Object> metadata) {
    return SessionEvent.builder()
        .sessionId(session.toString())
        .timestamp(turn.at())
        .message(message)
        .metadata(metadata)
        .build();
  }
}
