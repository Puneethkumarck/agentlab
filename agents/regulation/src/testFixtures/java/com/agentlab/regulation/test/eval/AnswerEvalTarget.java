package com.agentlab.regulation.test.eval;

import com.agentlab.platform.eval.CaseRun;
import com.agentlab.platform.eval.EvalCase;
import com.agentlab.platform.eval.EvalTarget;
import com.agentlab.platform.eval.SourceEvidence;
import com.agentlab.platform.eval.test.support.RecordingChatModel;
import com.agentlab.platform.eval.test.support.SavedRun;
import com.agentlab.platform.eval.test.support.TranscriptFiles;
import com.agentlab.regulation.application.question.QuestionHandler;
import com.agentlab.regulation.domain.answer.AnswerRun;
import com.agentlab.regulation.domain.answer.Citation;
import com.agentlab.regulation.domain.answer.Question;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.stream.IntStream;

import org.jspecify.annotations.Nullable;

@Slf4j
@RequiredArgsConstructor
final class AnswerEvalTarget implements EvalTarget {

  private final QuestionHandler questions;
  private final RecordingChatModel recorder;
  private final Path transcripts;

  @Override
  public CaseRun run(EvalCase evalCase) {
    recorder.reset();
    var run = ask(evalCase);
    TranscriptFiles.write(transcripts, evalCase, run, recorder.recording().exchanges());
    return run;
  }

  private CaseRun ask(EvalCase evalCase) {
    try {
      return switch (questions.ask(new Question(evalCase.question(), List.of()), null)) {
        case AnswerRun.Answered answered -> answered(answered);
        case AnswerRun.NotFound notFound ->
            recorded(
                notFound.outcome().name(),
                AnswerText.notFound(notFound.missingPart(), notFound.outsideAct()),
                List.of());
        case AnswerRun.Stopped stopped -> recorded(stopped.outcome().name(), null, List.of());
      };
    } catch (RuntimeException failure) {
      log.warn("Eval case {} ended in an error", evalCase.id(), failure);
      return recorded(SavedRun.ERROR, null, List.of());
    }
  }

  private CaseRun answered(AnswerRun.Answered answered) {
    var sources =
        answered.claims().stream().flatMap(claim -> claim.citations().stream()).distinct().toList();
    return recorded(answered.outcome().name(), AnswerText.of(answered.claims(), sources), sources);
  }

  private CaseRun recorded(String outcome, @Nullable String answer, List<Citation> sources) {
    var recording = recorder.recording();
    var evidence =
        IntStream.range(0, sources.size())
            .mapToObj(index ->
                new SourceEvidence(
                    index, sources.get(index).address().toString(), sources.get(index).text()))
            .toList();
    return new CaseRun(
        outcome,
        answer,
        evidence.stream().map(SourceEvidence::index).toList(),
        evidence,
        recording.toolCalls(),
        recording.toolResults(),
        recording.models(),
        recording.usage(),
        recording.cost(),
        Duration.ZERO);
  }
}
