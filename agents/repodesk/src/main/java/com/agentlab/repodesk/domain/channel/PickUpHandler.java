package com.agentlab.repodesk.domain.channel;

import com.agentlab.repodesk.domain.answer.AnswerRun;
import com.agentlab.repodesk.domain.answer.Question;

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
    if (delivery.status() == DeliveryStatus.WORKING || delivery.kind() == DeliveryKind.MENTION) {
      return handler.answer(delivery);
    }
    var question = channel.question(message).filter(asked -> !asked.isEmpty());
    if (question.isEmpty()) {
      recorder.finish(delivery, DeliveryEnd.ignored());
    }
    return question.flatMap((Question asked) -> handler.handle(delivery, asked));
  }
}
