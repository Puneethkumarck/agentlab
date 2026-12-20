package com.agentlab.repodesk.domain.channel;

import com.agentlab.repodesk.domain.exceptions.SlackClientException;
import com.agentlab.repodesk.domain.spending.DailyCap;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.util.Optional;

import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class OfferHandler {

  private final SlackChannel channel;
  private final DeliveryRepository deliveries;
  private final DeliveryRecorder recorder;
  private final DailyCap cap;

  public void offer(Delivery delivery) {
    var message = delivery.message();
    deliveries.offer(delivery);
    try {
      channel.showOffer(message);
    } catch (SlackClientException failure) {
      recorder.finish(delivery, DeliveryEnd.ignored());
      throw failure;
    }
  }

  public Optional<Delivery> accept(Reaction reaction) {
    if (!reaction.isOffer() || reaction.user().equals(channel.agentId())) {
      return Optional.empty();
    }
    if (cap.reachedOn().isPresent()) {
      log.info(
          "Offer not taken, daily cap reached channel={} message={}",
          reaction.channel(),
          reaction.message());
      return Optional.empty();
    }
    var accepted = deliveries.takeOffer(reaction.channel(), reaction.message());
    accepted.ifPresent(offer ->
        log.info("Offer accepted channel={} message={}", reaction.channel(), reaction.message()));
    return accepted;
  }
}
