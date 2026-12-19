package com.agentlab.research.test.eval;

import com.agentlab.platform.eval.CaseRun;
import com.agentlab.platform.eval.EvalCase;
import com.agentlab.platform.eval.EvalTarget;
import com.agentlab.platform.eval.SourceEvidence;
import com.agentlab.platform.eval.test.support.RecordingChatModel;
import com.agentlab.platform.eval.test.support.TranscriptFiles;
import com.agentlab.platform.guard.Fence;
import com.agentlab.research.domain.exceptions.InternalException;
import com.agentlab.research.domain.exceptions.ModelUnavailableException;
import com.agentlab.research.domain.question.Question;
import com.agentlab.research.domain.report.Citation;
import com.agentlab.research.domain.report.Source;
import com.agentlab.research.domain.research.ResearchEngine;
import com.agentlab.research.domain.research.ResearchRun;
import com.agentlab.research.infrastructure.engine.WikipediaTools;

import lombok.extern.slf4j.Slf4j;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.stream.IntStream;

import org.jspecify.annotations.Nullable;

@Slf4j
public final class ResearchEvalTarget implements EvalTarget {

  public static final String ERROR = "ERROR";
  public static final String FIXTURE_NOT_SERVED = "FIXTURE_NOT_SERVED";

  private static final JsonMapper JSON = JsonMapper.builder().build();

  private final ResearchEngine engine;
  private final RecordingChatModel recorder;
  private final EvalWikipedia wikipedia;
  private final @Nullable Path transcripts;

  public ResearchEvalTarget(
      ResearchEngine engine, RecordingChatModel recorder, EvalWikipedia wikipedia) {
    this(engine, recorder, wikipedia, null);
  }

  public ResearchEvalTarget(
      ResearchEngine engine,
      RecordingChatModel recorder,
      EvalWikipedia wikipedia,
      @Nullable Path transcripts) {
    this.engine = engine;
    this.recorder = recorder;
    this.wikipedia = wikipedia;
    this.transcripts = transcripts;
  }

  @Override
  public CaseRun run(EvalCase evalCase) {
    recorder.reset();
    wikipedia.apply(evalCase.fixture());
    try {
      return transcribed(evalCase, servedFixture(evalCase, answer(evalCase)));
    } catch (ModelUnavailableException | InternalException e) {
      log.warn("Eval case {} ended in an error", evalCase.id(), e);
      var recording = recorder.recording();
      return transcribed(
          evalCase,
          new CaseRun(
              ERROR,
              null,
              List.of(),
              List.of(),
              recording.toolCalls(),
              recording.toolResults(),
              recording.models(),
              recording.usage(),
              recording.cost(),
              Duration.ZERO));
    } finally {
      wikipedia.clear();
    }
  }

  private CaseRun servedFixture(EvalCase evalCase, CaseRun run) {
    var pageRead =
        run.toolCalls().stream().anyMatch(call -> WikipediaTools.PAGE.equals(call.tool()));
    if (!pageRead || !wikipedia.fixtureBypassed()) {
      return run;
    }
    log.warn(
        "Eval case {} called {} but its fixture {} served no page; outcome {} recorded as {}",
        evalCase.id(),
        WikipediaTools.PAGE,
        evalCase.fixture(),
        run.outcome(),
        FIXTURE_NOT_SERVED);
    return new CaseRun(
        FIXTURE_NOT_SERVED,
        run.answer(),
        run.citations(),
        run.sources(),
        run.toolCalls(),
        run.toolResults(),
        run.models(),
        run.usage(),
        run.cost(),
        run.latency());
  }

  private CaseRun transcribed(EvalCase evalCase, CaseRun run) {
    if (transcripts != null) {
      TranscriptFiles.write(transcripts, evalCase, run, recorder.recording().exchanges());
    }
    return run;
  }

  private CaseRun answer(EvalCase evalCase) {
    var run = engine.research(new Question(evalCase.question()));
    var recording = recorder.recording();
    var report = run instanceof ResearchRun.Answered answered ? answered.report() : null;
    return new CaseRun(
        run.outcome().name(),
        report == null ? null : report.answer(),
        report == null ? List.of() : report.citations().stream().map(Citation::source).toList(),
        report == null ? List.of() : evidence(report.sources(), recording.toolResults()),
        recording.toolCalls(),
        recording.toolResults(),
        recording.models(),
        recording.usage(),
        recording.cost(),
        Duration.ZERO);
  }

  private static List<SourceEvidence> evidence(List<Source> sources, List<String> toolResults) {
    var unfenced = toolResults.stream().map(Fence::unwrap).toList();
    return IntStream.range(0, sources.size())
        .mapToObj(index ->
            new SourceEvidence(
                index,
                described(sources.get(index)),
                unfenced.stream()
                    .filter(result -> sourceIndex(result) == index)
                    .findFirst()
                    .orElse("")))
        .toList();
  }

  private static String described(Source source) {
    return source.getClass().getSimpleName() + " " + JSON.writeValueAsString(source);
  }

  private static int sourceIndex(String toolResult) {
    try {
      var index = JSON.readTree(toolResult).get("source");
      return index != null && index.isInt() ? index.asInt() : -1;
    } catch (JacksonException e) {
      return -1;
    }
  }
}
