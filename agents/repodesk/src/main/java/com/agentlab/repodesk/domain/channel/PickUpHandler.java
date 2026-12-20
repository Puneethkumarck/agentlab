package com.agentlab.repodesk.domain.channel;

import com.agentlab.repodesk.domain.answer.AnswerRun;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class PickUpHandler {

  private final DeliveryRepository deliveries;
  private final DeliveryHandler handler;
  private final SlackChannel channel;
  private final DeliveryRecorder recorder;
  private final QuestionReplier replier;

  public List<Delivery> unfinished() {
    return deliveries.unfinished();
  }

  public boolean isAlreadyAnswered(Delivery delivery) {
    var message = delivery.message();
    var own = channel.ownRepliesAfter(message);
    var recorded = deliveries.recordedReplies(message.channel(), own);
    var reply = own.stream().filter(posted -> !recorded.contains(posted)).findFirst();
    reply.ifPresent(found -> {
      log.info("Reply found channel={} message={}", message.channel(), message.timestamp());
      deliveries.finish(delivery, DeliveryEnd.replied(found));
      replier.showDone(message);
    });
    return reply.isPresent();
  }

  public Optional<AnswerRun> resume(Delivery delivery) {
    var message = delivery.message();
    log.info(
        "Picked up channel={} message={} status={}",
        message.channel(),
        message.timestamp(),
        delivery.status());
    var asked =
        channel
            .question(message)
            .filter(text -> !text.isEmpty() || delivery.kind() == DeliveryKind.MENTION);
    if (asked.isEmpty()) {
      recorder.finish(delivery, DeliveryEnd.ignored());
      replier.showDone(message);
      return Optional.empty();
    }
    var question =
        message.isReply() ? asked.get().inThread(channel.threadBefore(message)) : asked.get();
    return delivery.kind() == DeliveryKind.MESSAGE && delivery.status() == DeliveryStatus.WORKING
        ? handler.answer(delivery, question)
        : handler.handle(delivery, question);
  }
}
