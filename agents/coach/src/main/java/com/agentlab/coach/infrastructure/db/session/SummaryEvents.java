package com.agentlab.coach.infrastructure.db.session;

import static lombok.AccessLevel.PRIVATE;

import com.agentlab.coach.domain.session.StudySession;
import com.agentlab.coach.domain.session.Summary;

import lombok.NoArgsConstructor;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.session.Session;
import org.springframework.ai.session.SessionEvent;
import org.springframework.ai.session.compaction.CompactionBoundary;
import org.springframework.ai.session.compaction.CompactionRequest;
import org.springframework.ai.session.compaction.WindowCompactionStrategy;

@NoArgsConstructor(access = PRIVATE)
final class SummaryEvents {

  static List<SessionEvent> of(StudySession session, List<SessionEvent> view, Summary summary) {
    var id = session.id().toString();
    var logged = Session.builder().id(id).createdAt(session.openedAt()).build();
    return WindowCompactionStrategy.builder()
        .lastTurns(session.turns().size() - summary.lastTurn())
        .summarizer(covered -> List.of(new AssistantMessage(summary.text())))
        .build()
        .compact(CompactionRequest.of(logged, view))
        .toEvents(id);
  }

  static Optional<Summary> newest(List<SessionEvent> log) {
    var view = CompactionBoundary.project(log).stream().filter(SessionEvent::hasMessage).toList();
    return view.stream()
        .filter(SessionEvent::isSynthetic)
        .findFirst()
        .map(event -> Objects.requireNonNull(event.getMessage().getText()))
        .map(text -> new Summary(text, TurnEvents.turns(view).getFirst().number() - 1));
  }
}
