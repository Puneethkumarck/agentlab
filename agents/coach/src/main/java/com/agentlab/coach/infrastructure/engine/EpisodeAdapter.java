package com.agentlab.coach.infrastructure.engine;

import com.agentlab.coach.application.config.EpisodeProperties;
import com.agentlab.coach.domain.course.Course;
import com.agentlab.coach.domain.episode.Episode;
import com.agentlab.coach.domain.episode.EpisodeRun;
import com.agentlab.coach.domain.episode.EpisodeWriter;
import com.agentlab.coach.domain.exceptions.ModelServerException;
import com.agentlab.coach.domain.exceptions.ModelUnavailableException;
import com.agentlab.coach.domain.session.StudySession;
import com.agentlab.coach.domain.session.Turn;
import com.agentlab.platform.audit.AuditLog;
import com.agentlab.platform.run.RunContext;
import com.agentlab.platform.run.RunId;
import com.agentlab.platform.run.RunOutcome;
import com.agentlab.platform.stage.StageCaller;
import com.agentlab.platform.stage.StageInput;
import com.agentlab.platform.stage.StageOutput;
import com.agentlab.platform.stage.StageReply;
import com.agentlab.platform.telemetry.RunTelemetry;

import com.anthropic.errors.AnthropicException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.util.Objects;

import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class EpisodeAdapter implements EpisodeWriter {

  private final StageCaller episodeCall;
  private final CoachPrompts prompts;
  private final ModelOptionsFactory options;
  private final EpisodeProperties properties;
  private final Course course;
  private final AuditLog audit;
  private final RunTelemetry telemetry;

  @Override
  public EpisodeRun write(StudySession session) {
    var run = RunContext.startWorkflow(RunId.random(), properties.run().budget(), audit);
    var span = telemetry.start(run.id(), options.modelId());
    var outcome = RunTelemetry.ERROR;
    try {
      var result = write(run, session);
      outcome = result.outcome().name();
      return result;
    } catch (RuntimeException failure) {
      span.fail(failure);
      throw failure;
    } finally {
      span.finish(run, outcome, prompts.episodeVersion());
    }
  }

  private EpisodeRun write(RunContext run, StudySession session) {
    return switch (call(run, session)) {
      case StageReply.Valid<EpisodeReply>(var reply) ->
          new EpisodeRun.Written(run.id(), episode(session, reply));
      case StageReply.Invalid<EpisodeReply>(var problems) -> {
        log.warn("Run {} wrote no valid episode: {}", run.id(), String.join("; ", problems));
        yield new EpisodeRun.Stopped(run.id(), RunOutcome.INVALID_ANSWER);
      }
      case StageReply.Stopped<EpisodeReply>(var stop) -> new EpisodeRun.Stopped(run.id(), stop);
    };
  }

  private StageReply<EpisodeReply> call(RunContext run, StudySession session) {
    var numbers = session.shownTurns().stream().map(Turn::number).toList();
    var output =
        StageOutput.of(
            "episode",
            EpisodeReply.class,
            reply -> Episode.problems(course, reply.concepts(), reply.hard(), reply.nextStep()));
    try {
      return episodeCall.call(
          run, prompts.episode(session), new StageInput("turns", numbers), output);
    } catch (com.agentlab.platform.advisor.ModelUnavailableException exception) {
      throw ModelUnavailableException.forRun(run.id(), exception);
    } catch (AnthropicException exception) {
      throw ModelServerException.forRun(run.id(), exception);
    }
  }

  private static Episode episode(StudySession session, EpisodeReply reply) {
    return Episode.builder()
        .session(session.id())
        .closedAt(Objects.requireNonNull(session.closedAt()))
        .concepts(reply.concepts())
        .hard(reply.hard().strip())
        .nextStep(reply.nextStep().strip())
        .build();
  }
}
