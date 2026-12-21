package com.agentlab.repodesk.domain.channel;

import com.agentlab.platform.run.RunId;

import org.jspecify.annotations.Nullable;

public record DeliveryEnd(DeliveryStatus status, @Nullable String reply, @Nullable RunId run) {

  public static DeliveryEnd answered(String reply, RunId run) {
    return new DeliveryEnd(DeliveryStatus.ANSWERED, reply, run);
  }

  public static DeliveryEnd replied(String reply) {
    return new DeliveryEnd(DeliveryStatus.ANSWERED, reply, null);
  }

  public static DeliveryEnd ignored() {
    return new DeliveryEnd(DeliveryStatus.IGNORED, null, null);
  }

  public static DeliveryEnd failed() {
    return new DeliveryEnd(DeliveryStatus.FAILED, null, null);
  }

  public static DeliveryEnd failed(String reply) {
    return new DeliveryEnd(DeliveryStatus.FAILED, reply, null);
  }
}
