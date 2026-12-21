package com.agentlab.repodesk.domain.channel;

import com.agentlab.repodesk.domain.exceptions.DatabaseUnavailableException;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class DeliveryRecorder {

  private final DeliveryRepository deliveries;

  public void working(Delivery delivery) {
    orGoOn(delivery, DeliveryStatus.WORKING, () -> deliveries.working(delivery));
  }

  public void finish(Delivery delivery, DeliveryEnd end) {
    orGoOn(delivery, end.status(), () -> deliveries.finish(delivery, end));
  }

  private static void orGoOn(Delivery delivery, DeliveryStatus status, Runnable save) {
    try {
      save.run();
    } catch (DatabaseUnavailableException failure) {
      log.error(
          "Status not saved channel={} message={} status={}",
          delivery.message().channel(),
          delivery.message().timestamp(),
          status,
          failure);
    }
  }
}
