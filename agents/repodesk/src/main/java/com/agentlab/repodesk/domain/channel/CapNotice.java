package com.agentlab.repodesk.domain.channel;

import com.agentlab.repodesk.domain.exceptions.SlackClientException;
import com.agentlab.repodesk.domain.exceptions.SlackServerException;
import com.agentlab.repodesk.domain.spending.DailyCap;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.time.LocalDate;

import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class CapNotice {

  private final DailyCap cap;
  private final NoticeRepository notices;
  private final SlackChannel channel;
  private final ReplyWriter writer;
  private final DeliveryRecorder recorder;
  private final QuestionReplier replier;
  private final WorkGate gate;

  public boolean holdsBack(Delivery delivery) {
    var day = cap.reachedOn();
    day.ifPresent(reached -> {
      var message = delivery.message();
      var first = notices.claim(reached, message);
      log.info(
          "Not answered, daily cap reached channel={} message={} notice={}",
          message.channel(),
          message.timestamp(),
          first);
      recorder.finish(
          delivery, first ? DeliveryEnd.replied(post(reached, message)) : DeliveryEnd.ignored());
      if (delivery.status() == DeliveryStatus.WORKING) {
        replier.showDone(message);
      }
    });
    return day.isPresent();
  }

  private String post(LocalDate day, MessageRef message) {
    gate.requireOpen();
    try {
      return channel.reply(message, writer.capReached());
    } catch (SlackClientException | SlackServerException failure) {
      notices.giveBack(day, message);
      throw failure;
    }
  }
}
