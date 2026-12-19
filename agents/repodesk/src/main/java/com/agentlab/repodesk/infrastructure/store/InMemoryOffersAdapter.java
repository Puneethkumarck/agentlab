package com.agentlab.repodesk.infrastructure.store;

import com.agentlab.repodesk.application.config.RepodeskProperties;
import com.agentlab.repodesk.domain.channel.MessageRef;
import com.agentlab.repodesk.domain.channel.Offers;

import lombok.RequiredArgsConstructor;

import java.time.Clock;
import java.time.Instant;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class InMemoryOffersAdapter implements Offers {

  private final Clock clock;
  private final RepodeskProperties properties;
  private final Map<Key, Offer> open = new ConcurrentHashMap<>();

  private record Key(String channel, String timestamp) {}

  private record Offer(MessageRef message, Instant end) {

    private boolean isOver(Instant now) {
      return now.isAfter(end);
    }
  }

  @Override
  public void open(MessageRef message) {
    var now = clock.instant();
    open.values().removeIf(offer -> offer.isOver(now));
    open.put(
        new Key(message.channel(), message.timestamp()),
        new Offer(message, now.plus(properties.offer().lifetime())));
  }

  @Override
  public Optional<MessageRef> take(String channel, String timestamp) {
    return Optional.ofNullable(open.remove(new Key(channel, timestamp)))
        .filter(offer -> !offer.isOver(clock.instant()))
        .map(Offer::message);
  }
}
