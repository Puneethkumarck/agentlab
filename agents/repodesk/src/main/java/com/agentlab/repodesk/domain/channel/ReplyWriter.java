package com.agentlab.repodesk.domain.channel;

import com.agentlab.repodesk.domain.answer.AnswerRun;
import com.agentlab.repodesk.domain.answer.OldPlans;
import com.agentlab.repodesk.domain.repository.RepositoryName;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class ReplyWriter {

  static final String NO_ANSWER =
      "I could not finish looking this up. Please ask again, or ask a smaller question.";
  static final String OLD_PLAN =
      "This comes only from an old plan. The code may have changed since.";

  private final RepositoryName repository;
  private final OldPlans oldPlans;

  public Reply write(AnswerRun run) {
    return switch (run) {
      case AnswerRun.Answered answered -> {
        var answer = answered.answer();
        var note = oldPlans.holdAll(answer.sources()) ? OLD_PLAN : "";
        yield new Reply(answer.plain(), answer.details(), answer.sources(), note);
      }
      case AnswerRun.NotFound notFound ->
          Reply.of("I could not find this in " + repository + ": " + notFound.missingPart());
      case AnswerRun.Stopped _ -> noAnswer();
    };
  }

  public Reply noAnswer() {
    return Reply.of(NO_ANSWER);
  }

  public Reply askForAQuestion() {
    return Reply.of("Ask me something about the code or the docs of " + repository + ".");
  }
}
