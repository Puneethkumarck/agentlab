package com.agentlab.repodesk.domain.channel;

import com.agentlab.repodesk.domain.answer.AnswerRun;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.util.Optional;

import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class MessageHandler {

  private final SlackChannel channel;
  private final QuestionReplier replier;
  private final OfferHandler offers;
  private final @Nullable Screener screener;

  public Optional<AnswerRun> handle(IncomingMessage incoming) {
    if (screener == null
        || !incoming.isToBeScreened()
        || incoming.question().mentions(channel.agentId())) {
      return Optional.empty();
    }
    var message = incoming.message();
    var question =
        message.isReply()
            ? incoming.question().inThread(channel.threadBefore(message))
            : incoming.question();
    var decision = screener.screen(question);
    log.info(
        "Screened channel={} message={} decision={}",
        message.channel(),
        message.timestamp(),
        decision);
    return switch (decision) {
      case ANSWER -> Optional.of(replier.reply(message, question));
      case OFFER -> {
        offers.offer(message);
        yield Optional.empty();
      }
      case IGNORE -> Optional.empty();
    };
  }
}
