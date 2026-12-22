package com.agentlab.coach.infrastructure.db.session;

import static lombok.AccessLevel.PRIVATE;

import com.agentlab.coach.domain.session.Summary;

import lombok.NoArgsConstructor;

import java.util.List;
import java.util.Objects;
import java.util.stream.IntStream;

import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.session.Session;
import org.springframework.ai.session.SessionEvent;
import org.springframework.ai.session.compaction.CompactionBoundary;
import org.springframework.ai.session.compaction.CompactionRequest;
import org.springframework.ai.session.compaction.WindowCompactionStrategy;

@NoArgsConstructor(access = PRIVATE)
final class SummaryEvents {

  static List<SessionEvent> of(Session session, List<SessionEvent> log, Summary summary) {
    var view = view(log);
    var kept = TurnEvents.turns(view).getLast().number() - summary.lastTurn();
    return WindowCompactionStrategy.builder()
        .lastTurns(kept)
        .summarizer(covered -> List.of(new AssistantMessage(summary.text())))
        .build()
        .compact(CompactionRequest.of(session, view))
        .toEvents(session.id());
  }

  static List<Summary> summaries(List<SessionEvent> log) {
    return IntStream.range(0, log.size())
        .filter(index -> log.get(index).isSynthetic())
        .mapToObj(index -> newest(log.subList(0, index + 1)))
        .toList();
  }

  private static Summary newest(List<SessionEvent> log) {
    var text = Objects.requireNonNull(log.getLast().getMessage().getText());
    return new Summary(text, TurnEvents.turns(view(log)).getFirst().number() - 1);
  }

  private static List<SessionEvent> view(List<SessionEvent> log) {
    return CompactionBoundary.project(log).stream().filter(SessionEvent::hasMessage).toList();
  }
}
