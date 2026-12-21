package com.agentlab.repodesk.domain.channel;

import com.agentlab.repodesk.domain.exceptions.DatabaseUnavailableException;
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
      var first = notices.claim(reached, delivery.message());
      clearMark(delivery);
      end(delivery, first ? DeliveryEnd.replied(post(reached, delivery)) : DeliveryEnd.ignored());
    });
    return day.isPresent();
  }

  public boolean holdsBackSilently(Delivery delivery) {
    if (cap.reachedOn().isEmpty()) {
      return false;
    }
    clearMark(delivery);
    end(delivery, DeliveryEnd.ignored());
    return true;
  }

  private void clearMark(Delivery delivery) {
    if (delivery.status() == DeliveryStatus.WORKING) {
      replier.showDone(delivery.message());
    }
  }

  private void end(Delivery delivery, DeliveryEnd end) {
    log.info(
        "Not answered, daily cap reached channel={} message={} status={}",
        delivery.message().channel(),
        delivery.message().timestamp(),
        end.status());
    recorder.finish(delivery, end);
  }

  private String post(LocalDate day, Delivery delivery) {
    gate.requireOpen();
    try {
      return channel.reply(delivery.message(), writer.capReached());
    } catch (SlackClientException | SlackServerException failure) {
      giveBack(day, delivery.message(), failure);
      throw failure;
    }
  }

  private void giveBack(LocalDate day, MessageRef message, RuntimeException failure) {
    try {
      notices.giveBack(day, message);
    } catch (DatabaseUnavailableException unsaved) {
      failure.addSuppressed(unsaved);
    }
  }
}
