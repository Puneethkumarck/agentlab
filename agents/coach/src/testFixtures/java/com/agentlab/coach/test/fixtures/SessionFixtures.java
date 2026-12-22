package com.agentlab.coach.test.fixtures;

import static lombok.AccessLevel.PRIVATE;

import com.agentlab.coach.domain.session.CoachReply;
import com.agentlab.coach.domain.session.Learner;
import com.agentlab.coach.domain.session.LearnerMessage;
import com.agentlab.coach.domain.session.StudySession;
import com.agentlab.coach.domain.session.StudySessionRepository;
import com.agentlab.coach.domain.session.Summary;
import com.agentlab.coach.domain.session.Turn;
import com.agentlab.platform.run.RunId;

import lombok.NoArgsConstructor;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.stream.IntStream;

import org.jspecify.annotations.Nullable;

@NoArgsConstructor(access = PRIVATE)
public final class SessionFixtures {

  public static final Learner ADA = new Learner("ada");
  public static final Instant MONDAY = Instant.parse("2026-12-21T09:00:00Z");

  public static StudySession emptySession() {
    return StudySession.builder()
        .id(new UUID(0, 1))
        .learner(ADA)
        .openedAt(MONDAY)
        .turns(List.of())
        .summaries(List.of())
        .build();
  }

  public static Turn turn(int number, String... concepts) {
    return Turn.builder()
        .number(number)
        .runId(new RunId(new UUID(1, number)))
        .at(MONDAY.plusSeconds(60L * number))
        .message(new LearnerMessage("Message " + number, null))
        .reply(CoachReply.answered("Reply " + number, List.of(concepts)))
        .build();
  }

  public static StudySession sessionOfTurns(int count) {
    return emptySession().toBuilder()
        .turns(IntStream.rangeClosed(1, count).mapToObj(number -> turn(number, "wind")).toList())
        .build();
  }

  public static StudySession summarised(StudySession session, int lastTurn) {
    return session.summarisedBy(new Summary("What was said.", lastTurn));
  }

  public static void storeNext(
      StudySessionRepository sessions, StudySession session, @Nullable Summary summary, Turn turn) {
    var held = sessions.hold(session.learner(), session.id(), Duration.ofMinutes(3)).orElseThrow();
    sessions.store(held, summary, turn);
  }
}
