package com.agentlab.repodesk.domain.channel;

import com.agentlab.repodesk.domain.answer.AnswerRun;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.util.Optional;

import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class OfferHandler {

  private final SlackChannel channel;
  private final Offers offers;
  private final QuestionReplier replier;

  public void offer(MessageRef message) {
    offers.open(message);
    try {
      channel.showOffer(message);
    } catch (RuntimeException failure) {
      offers.take(message.channel(), message.timestamp());
      throw failure;
    }
  }

  public Optional<AnswerRun> accept(Reaction reaction) {
    if (!reaction.isOffer() || reaction.user().equals(channel.agentId())) {
      return Optional.empty();
    }
    return offers
        .take(reaction.channel(), reaction.message())
        .flatMap(message -> {
          log.info("Offer accepted channel={} message={}", message.channel(), message.timestamp());
          return replier.replyToOffered(message);
        });
  }
}
