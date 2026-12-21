package com.agentlab.repodesk.domain.channel;

import com.agentlab.repodesk.domain.answer.AnswerRun;
import com.agentlab.repodesk.domain.answer.Question;

import lombok.RequiredArgsConstructor;

import java.util.Optional;

import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class MentionHandler {

  private final QuestionReplier replier;

  public Optional<AnswerRun> handle(Delivery mention, Question question) {
    if (question.isEmpty()) {
      replier.askForAQuestion(mention);
      return Optional.empty();
    }
    return Optional.of(replier.reply(mention, question));
  }
}
