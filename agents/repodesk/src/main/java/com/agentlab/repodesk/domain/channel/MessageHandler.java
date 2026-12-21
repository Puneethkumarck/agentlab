package com.agentlab.repodesk.domain.channel;

import com.agentlab.repodesk.domain.answer.AnswerRun;
import com.agentlab.repodesk.domain.answer.Question;
import com.agentlab.repodesk.domain.spending.DailyCap;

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
  private final DeliveryRecorder recorder;
  private final DailyCap cap;
  private final CapNotice notice;
  private final @Nullable Screener screener;

  public Optional<AnswerRun> handle(Delivery delivery, Question asked) {
    if (screener == null || cap.reachedOn().isPresent() || asked.mentions(channel.agentId())) {
      recorder.finish(delivery, DeliveryEnd.ignored());
      return Optional.empty();
    }
    var message = delivery.message();
    var question =
        message.isReply() && asked.thread() == null
            ? asked.inThread(channel.threadBefore(message))
            : asked;
    var decision = screener.screen(question);
    log.info(
        "Screened channel={} message={} decision={}",
        message.channel(),
        message.timestamp(),
        decision);
    return switch (decision) {
      case ANSWER ->
          notice.holdsBack(delivery)
              ? Optional.empty()
              : Optional.of(replier.reply(delivery, question));
      case OFFER -> {
        offers.offer(delivery);
        yield Optional.empty();
      }
      case IGNORE -> {
        recorder.finish(delivery, DeliveryEnd.ignored());
        yield Optional.empty();
      }
    };
  }
}
