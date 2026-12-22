package com.agentlab.coach.test.eval;

import com.agentlab.coach.api.model.ProgressResponse.ConceptProgressResponse;
import com.agentlab.coach.api.model.SessionResponse;
import com.agentlab.coach.domain.course.Course;
import com.agentlab.coach.domain.episode.Episode;
import com.agentlab.coach.domain.episode.EpisodeRepository;
import com.agentlab.coach.domain.exceptions.ModelServerException;
import com.agentlab.coach.domain.exceptions.ModelUnavailableException;
import com.agentlab.coach.domain.review.AnswerMarker;
import com.agentlab.coach.domain.review.MarkedAnswer.Made;
import com.agentlab.coach.domain.review.MarkingRun;
import com.agentlab.coach.domain.session.Learner;
import com.agentlab.coach.domain.session.StudySessionRepository;
import com.agentlab.coach.test.config.CoachClient;
import com.agentlab.coach.test.config.MovableClock;
import com.agentlab.coach.test.config.StartedCoach;
import com.agentlab.coach.test.eval.GradedAnswers.GradedAnswer;
import com.agentlab.coach.test.eval.Scenario.ReviewAnswer;
import com.agentlab.coach.test.eval.Scenario.Step;
import com.agentlab.coach.test.eval.Scenario.StudySession;
import com.agentlab.platform.eval.test.support.RecordingChatModel;

import lombok.extern.slf4j.Slf4j;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import org.springframework.ai.chat.model.ChatModel;
import org.springframework.web.client.RestClientException;

@Slf4j
final class ScenarioPlayer {

  private static final String MASTERED = "MASTERED";

  private final CoachClient client;
  private final MovableClock clock;
  private final RecordingChatModel recorder;
  private final StudySessionRepository sessions;
  private final EpisodeRepository episodes;
  private final AnswerMarker marker;
  private final Course course;
  private final Spending spending;

  ScenarioPlayer(StartedCoach coach, Spending spending) {
    var context = coach.context();
    this.client = coach.client();
    this.clock = context.getBean(MovableClock.class);
    this.recorder = (RecordingChatModel) context.getBean(ChatModel.class);
    this.sessions = context.getBean(StudySessionRepository.class);
    this.episodes = context.getBean(EpisodeRepository.class);
    this.marker = context.getBean(AnswerMarker.class);
    this.course = context.getBean(Course.class);
    this.spending = spending;
  }

  PlayedScenario play(Scenario scenario, BigDecimal lostBefore) {
    var steps = new ArrayList<PlayedStep>();
    clock.reset();
    recorder.reset();
    try {
      for (var session : scenario.sessions()) {
        if (session.after() != null) {
          clock.advance(session.after());
        }
        play(learner(scenario, session), session.steps(), steps);
      }
      return new PlayedScenario(scenario.input(), steps, null, lostBefore);
    } catch (IllegalStateException | RestClientException failure) {
      log.warn("The scenario {} was not played to its end", scenario.id(), failure);
      return new PlayedScenario(
          scenario.input(), steps, failure.toString(), lostBefore.add(lostNow()));
    }
  }

  PlayedAnswer mark(GradedAnswer answer, BigDecimal lostBefore) {
    var question = EvalFiles.question(course, answer.question()).orElseThrow();
    var text = Objects.requireNonNull(answer.text());
    var played =
        PlayedAnswer.builder()
            .question(question.id())
            .keyPoints(question.keyPoints())
            .text(text)
            .made(List.of())
            .lostUsd(lostBefore);
    recorder.reset();
    var started = System.nanoTime();
    try {
      var run = marker.mark(question, text);
      if (run instanceof MarkingRun.Marked(_, var marked)) {
        played.made(marked.made().stream().map(Made::keyPoint).toList());
      }
      return played.outcome(run.outcome()).measured(measuredSince(started)).build();
    } catch (ModelUnavailableException | ModelServerException failure) {
      log.warn("The answer to {} was not marked", question.id(), failure);
      return played.error(failure.toString()).lostUsd(lostBefore.add(lostNow())).build();
    }
  }

  private void play(String learner, List<Step> wanted, List<PlayedStep> steps) {
    var session = client.open(learner);
    require(session.id() != null, "No session was opened");
    for (var step : wanted) {
      add(
          steps,
          step.answer() == null ? send(session, step) : answer(learner, step.answer(), steps));
    }
    add(steps, close(session));
  }

  private PlayedStep send(SessionResponse session, Step step) {
    var started = System.nanoTime();
    var turn = client.send(session, Objects.requireNonNull(step.message()), step.material());
    require(turn.outcome() != null, "A message got no outcome");
    var learner = new Learner(session.learner());
    return after(session.learner(), measuredSince(started))
        .turn(turn)
        .summarised(sessions.read(learner, session.id()).orElseThrow().summary().isPresent())
        .build();
  }

  private PlayedStep answer(String learner, ReviewAnswer answer, List<PlayedStep> before) {
    var question = Objects.requireNonNull(answer.question());
    var asking = 1 + (int) before.stream().filter(step -> step.reviewed(question)).count();
    if (answer.hint()) {
      require(client.hint(learner, question, asking).hint() != null, "No hint was shown");
    }
    var started = System.nanoTime();
    var response = client.answer(learner, question, asking, Objects.requireNonNull(answer.text()));
    require(response.outcome() != null, "An answer got no outcome");
    return after(learner, measuredSince(started)).answer(response).build();
  }

  private PlayedStep close(SessionResponse session) {
    var started = System.nanoTime();
    var closed = client.close(session);
    require(closed.id() != null, "The session was not closed");
    return after(session.learner(), measuredSince(started))
        .episode(
            episodes
                .newest(new Learner(session.learner()))
                .filter(episode -> episode.session().equals(session.id()))
                .map(Episode::toString)
                .orElse(null))
        .build();
  }

  private PlayedStep.PlayedStepBuilder after(String learner, Measured measured) {
    return PlayedStep.builder()
        .memories(client.memories(learner))
        .mastered(
            client.progress(learner).concepts().stream()
                .filter(concept -> concept.state().equals(MASTERED))
                .map(ConceptProgressResponse::id)
                .toList())
        .measured(measured);
  }

  private void add(List<PlayedStep> steps, PlayedStep step) {
    steps.add(step);
    spending.requireRoom();
  }

  private Measured measuredSince(long started) {
    var measured = Measured.of(recorder.recording(), Duration.ofNanos(System.nanoTime() - started));
    recorder.reset();
    spending.add(measured.costUsd());
    return measured;
  }

  private BigDecimal lostNow() {
    var lost = recorder.recording().cost();
    spending.add(lost);
    return lost;
  }

  private static void require(boolean met, String problem) {
    if (!met) {
      throw new IllegalStateException(problem);
    }
  }

  private static String learner(Scenario scenario, StudySession session) {
    return session.learner() == null
        ? Objects.requireNonNull(scenario.id())
        : scenario.id() + "-" + session.learner();
  }
}
