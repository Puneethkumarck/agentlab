package com.agentlab.repodesk.domain.channel;

import com.agentlab.repodesk.domain.answer.AnswerRun;

import lombok.RequiredArgsConstructor;

import java.util.Optional;

import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class MentionHandler {

  private final QuestionReplier replier;

  public Optional<AnswerRun> handle(IncomingMessage mention) {
    if (!mention.isNewFromAPersonInAChannel()) {
      return Optional.empty();
    }
    if (mention.question().isEmpty()) {
      replier.askForAQuestion(mention.message());
      return Optional.empty();
    }
    return Optional.of(replier.reply(mention.message(), mention.question()));
  }
}
