package com.agentlab.repodesk.domain.answer;

import com.agentlab.platform.run.RunId;
import com.agentlab.platform.run.RunOutcome;

import java.util.List;
import java.util.Objects;

import org.jspecify.annotations.Nullable;

public sealed interface AnswerRun {

  int MAX_PLAIN_SENTENCES = 3;

  RunId runId();

  RunOutcome outcome();

  static AnswerRun answered(RunId runId, FinalAnswer answer, List<Source> read) {
    var cited = answer.sources().stream().distinct().map(number -> read.get(number - 1)).toList();
    var kind = Objects.requireNonNull(answer.kind(), "a valid answer has a kind");
    var third = Sentences.endOf(MAX_PLAIN_SENTENCES, answer.plain());
    var end =
        Sentences.of(answer.plain().substring(third)).isEmpty() ? answer.plain().length() : third;
    var plain = answer.plain().substring(0, end);
    var rest = answer.plain().substring(end).strip();
    var details = rest.isEmpty() ? answer.details() : rest + "\n\n" + answer.details();
    return new Answered(
        runId, new Answer(kind, plain, details, answer.table(), answer.diagram(), cited));
  }

  record Answered(RunId runId, Answer answer) implements AnswerRun {

    @Override
    public RunOutcome outcome() {
      return RunOutcome.ANSWERED;
    }
  }

  record NotFound(RunId runId, String missingPart) implements AnswerRun {

    @Override
    public RunOutcome outcome() {
      return RunOutcome.NOT_FOUND;
    }
  }

  record Stopped(RunId runId, RunOutcome outcome) implements AnswerRun {}

  record Unread(RunId runId, RunOutcome outcome, @Nullable String missingPart)
      implements AnswerRun {}
}
