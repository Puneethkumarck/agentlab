package com.agentlab.repodesk.domain.channel;

import java.util.List;
import java.util.Optional;
import java.util.Set;

public interface DeliveryRepository {

  boolean save(Delivery delivery);

  void working(Delivery delivery);

  void finish(Delivery delivery, DeliveryEnd end);

  void offer(Delivery delivery);

  Optional<Delivery> takeOffer(String channel, String timestamp);

  List<Delivery> unfinished();

  Set<String> recordedReplies(String channel, List<String> timestamps);
}
