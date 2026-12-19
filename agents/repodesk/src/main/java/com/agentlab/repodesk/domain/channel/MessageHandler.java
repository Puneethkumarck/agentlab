package com.agentlab.repodesk.domain.channel;

import com.agentlab.repodesk.domain.answer.AnswerRun;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.util.Optional;

import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class MessageHandler {

  private final SlackChannel channel;
  private final Optional<Screener> screener;
  private final QuestionReplier replier;

  public Optional<AnswerRun> handle(IncomingMessage incoming) {
    return screener
        .filter(_ -> incoming.isNewFromAPersonInAChannel() && !incoming.question().isEmpty())
        .filter(_ -> !incoming.question().mentions(channel.agentId()))
        .flatMap(screening -> handle(incoming, screening));
  }

  private Optional<AnswerRun> handle(IncomingMessage incoming, Screener screening) {
    var message = incoming.message();
    var question =
        message.isReply()
            ? incoming.question().inThread(channel.threadBefore(message))
            : incoming.question();
    var decision = screening.screen(question);
    log.info(
        "Screened channel={} message={} decision={}",
        message.channel(),
        message.timestamp(),
        decision);
    return decision == ScreeningDecision.ANSWER
        ? Optional.of(replier.reply(message, question))
        : Optional.empty();
  }
}
