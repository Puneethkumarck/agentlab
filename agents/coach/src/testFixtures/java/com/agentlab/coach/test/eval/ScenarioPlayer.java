package com.agentlab.coach.test.eval;

import static com.agentlab.coach.test.fixtures.EpisodeFixtures.episode;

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
import com.agentlab.coach.test.config.StartedCoach;
import com.agentlab.coach.test.eval.GradedAnswers.GradedAnswer;
import com.agentlab.coach.test.eval.Scenario.ReviewAnswer;
import com.agentlab.coach.test.eval.Scenario.Step;
import com.agentlab.coach.test.eval.Scenario.StudySession;
import com.agentlab.platform.eval.test.support.RecordingChatModel;
import com.agentlab.platform.test.clock.MovableClock;

import lombok.extern.slf4j.Slf4j;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import org.jspecify.annotations.Nullable;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.web.client.RestClientException;

@Slf4j
public final class ScenarioPlayer {

  private static final String MASTERED = "MASTERED";
  private static final int FIRST_ASKING = 1;

  private final CoachClient client;
  private final MovableClock clock;
  private final RecordingChatModel recorder;
  private final StudySessionRepository sessions;
  private final EpisodeRepository episodes;
  private final AnswerMarker marker;
  private final Course course;
  private final Spending spending;

  public ScenarioPlayer(StartedCoach coach, Spending spending) {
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

  public PlayedScenario play(Scenario scenario, BigDecimal lostBefore) {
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
      return played
          .outcome(run.outcome())
          .measured(measured(Duration.ofNanos(System.nanoTime() - started)))
          .build();
    } catch (ModelUnavailableException | ModelServerException failure) {
      log.warn("The answer to {} was not marked", question.id(), failure);
      return played.error(failure.toString()).lostUsd(lostBefore.add(lostNow())).build();
    }
  }

  private void play(String learner, List<Step> wanted, List<PlayedStep> steps) {
    var session = client.open(learner);
    require(session.id() != null, "No session was opened");
    for (var step : wanted) {
      spending.requireRoom();
      steps.add(step.answer() == null ? send(session, step) : answer(learner, step.answer()));
    }
    spending.requireRoom();
    steps.add(close(session));
  }

  private PlayedStep send(SessionResponse session, Step step) {
    var started = System.nanoTime();
    var turn = client.send(session, Objects.requireNonNull(step.message()), step.material());
    var time = Duration.ofNanos(System.nanoTime() - started);
    require(turn.outcome() != null, "A message got no outcome");
    return after(session.learner())
        .turn(turn)
        .summarised(summarised(session))
        .measured(measured(time))
        .build();
  }

  private PlayedStep answer(String learner, ReviewAnswer answer) {
    var question = Objects.requireNonNull(answer.question());
    if (answer.hint()) {
      require(client.hint(learner, question, FIRST_ASKING).hint() != null, "No hint was shown");
    }
    var started = System.nanoTime();
    var response =
        client.answer(learner, question, FIRST_ASKING, Objects.requireNonNull(answer.text()));
    var time = Duration.ofNanos(System.nanoTime() - started);
    require(response.outcome() != null, "An answer got no outcome");
    return after(learner).answer(response).measured(measured(time)).build();
  }

  private PlayedStep close(SessionResponse session) {
    var started = System.nanoTime();
    var closed = client.close(session);
    var time = Duration.ofNanos(System.nanoTime() - started);
    require(closed.id() != null, "The session was not closed");
    return after(session.learner()).episode(episode(session)).measured(measured(time)).build();
  }

  private boolean summarised(SessionResponse session) {
    var stored = sessions.read(new Learner(session.learner()), session.id());
    require(stored.isPresent(), "The session is gone");
    return stored.orElseThrow().summary().isPresent();
  }

  private @Nullable String episode(SessionResponse session) {
    return episodes
        .newest(new Learner(session.learner()))
        .filter(episode -> episode.session().equals(session.id()))
        .map(Episode::toString)
        .orElse(null);
  }

  private PlayedStep.PlayedStepBuilder after(String learner) {
    var concepts = client.progress(learner).concepts();
    require(concepts != null, "The progress could not be read");
    return PlayedStep.builder()
        .memories(client.memories(learner))
        .mastered(
            concepts.stream()
                .filter(concept -> concept.state().equals(MASTERED))
                .map(ConceptProgressResponse::id)
                .toList());
  }

  private Measured measured(Duration time) {
    var measured = Measured.of(recorder.recording(), time);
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
