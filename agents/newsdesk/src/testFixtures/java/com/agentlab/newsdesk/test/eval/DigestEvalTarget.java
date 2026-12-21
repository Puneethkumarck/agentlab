package com.agentlab.newsdesk.test.eval;

import com.agentlab.newsdesk.domain.digest.DigestEngine;
import com.agentlab.newsdesk.domain.digest.DigestRun;
import com.agentlab.newsdesk.domain.digest.EditorVerdict;
import com.agentlab.newsdesk.domain.digest.Variant;
import com.agentlab.newsdesk.domain.exceptions.ModelServerException;
import com.agentlab.newsdesk.domain.exceptions.ModelUnavailableException;
import com.agentlab.newsdesk.domain.newsday.NewsDay;
import com.agentlab.platform.eval.CaseRun;
import com.agentlab.platform.eval.EvalCase;
import com.agentlab.platform.eval.EvalTarget;
import com.agentlab.platform.eval.SourceEvidence;
import com.agentlab.platform.eval.test.support.RecordingChatModel;
import com.agentlab.platform.eval.test.support.TranscriptFiles;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import org.jspecify.annotations.Nullable;

@Slf4j
@RequiredArgsConstructor
public final class DigestEvalTarget implements EvalTarget {

  public static final String ERROR = "ERROR";

  private final DigestEngine engine;
  private final RecordingChatModel recorder;
  private final Map<String, LabelledDay> days;
  private final Map<String, EditorVerdict> verdicts;
  private final Variant variant;
  private final Path transcripts;

  @Override
  public CaseRun run(EvalCase evalCase) {
    recorder.reset();
    verdicts.remove(evalCase.question());
    var day = Objects.requireNonNull(days.get(evalCase.question())).day();
    var run = digest(evalCase, day);
    TranscriptFiles.write(transcripts, evalCase, run, recorder.recording().exchanges());
    return run;
  }

  private CaseRun digest(EvalCase evalCase, NewsDay day) {
    try {
      var run = WholeRuns.digest(engine, day, variant);
      var answer =
          run instanceof DigestRun.Answered answered ? DigestAnswer.of(answered.digest()) : null;
      if (run instanceof DigestRun.Answered answered && answered.editor() != null) {
        verdicts.put(evalCase.question(), answered.editor());
      }
      return recorded(run.outcome().name(), answer, day);
    } catch (ModelUnavailableException | ModelServerException failure) {
      log.warn("Eval case {} ended in an error", evalCase.id(), failure);
      return recorded(ERROR, null, day);
    }
  }

  private CaseRun recorded(String outcome, @Nullable DigestAnswer answer, NewsDay day) {
    var recording = recorder.recording();
    return new CaseRun(
        outcome,
        answer == null ? null : answer.toJson(),
        answer == null ? List.of() : answer.citedItems(),
        answer == null ? List.of() : evidence(day),
        List.of(),
        List.of(),
        recording.models(),
        recording.usage(),
        recording.cost(),
        Duration.ZERO);
  }

  private static List<SourceEvidence> evidence(NewsDay day) {
    return day.items().stream()
        .map(item -> new SourceEvidence(item.number(), item.title(), item.teaser()))
        .toList();
  }
}
