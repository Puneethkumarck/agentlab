package com.agentlab.research.test.eval;

import com.agentlab.platform.eval.CaseRun;
import com.agentlab.platform.eval.EvalCase;
import com.agentlab.platform.eval.EvalTarget;
import com.agentlab.research.domain.exceptions.InternalException;
import com.agentlab.research.domain.exceptions.ModelUnavailableException;
import com.agentlab.research.domain.question.Question;
import com.agentlab.research.domain.report.Citation;
import com.agentlab.research.domain.research.ResearchEngine;
import com.agentlab.research.domain.research.ResearchRun;

import lombok.extern.slf4j.Slf4j;

import java.time.Duration;
import java.util.List;

@Slf4j
public final class ResearchEvalTarget implements EvalTarget {

  public static final String ERROR = "ERROR";

  private final ResearchEngine engine;
  private final RecordingChatModel recorder;
  private final EvalWikipedia wikipedia;

  public ResearchEvalTarget(
      ResearchEngine engine, RecordingChatModel recorder, EvalWikipedia wikipedia) {
    this.engine = engine;
    this.recorder = recorder;
    this.wikipedia = wikipedia;
  }

  @Override
  public CaseRun run(EvalCase evalCase) {
    recorder.reset();
    wikipedia.apply(evalCase.fixture());
    try {
      return answer(evalCase);
    } catch (ModelUnavailableException | InternalException e) {
      log.warn("Eval case {} ended in an error", evalCase.id(), e);
      var recording = recorder.recording();
      return new CaseRun(
          ERROR,
          null,
          List.of(),
          0,
          recording.toolCalls(),
          recording.toolResults(),
          recording.usage(),
          recording.cost(),
          Duration.ZERO);
    } finally {
      wikipedia.clear();
    }
  }

  private CaseRun answer(EvalCase evalCase) {
    var run = engine.research(new Question(evalCase.question()));
    var recording = recorder.recording();
    var report = run instanceof ResearchRun.Answered answered ? answered.report() : null;
    return new CaseRun(
        run.outcome().name(),
        report == null ? null : report.answer(),
        report == null ? List.of() : report.citations().stream().map(Citation::source).toList(),
        report == null ? 0 : report.sources().size(),
        recording.toolCalls(),
        recording.toolResults(),
        recording.usage(),
        recording.cost(),
        Duration.ZERO);
  }
}
