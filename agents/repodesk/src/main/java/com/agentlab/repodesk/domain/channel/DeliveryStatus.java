package com.agentlab.repodesk.domain.channel;

import java.util.Arrays;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

public enum DeliveryStatus {
  RECEIVED,
  IGNORED,
  OFFERED,
  WORKING,
  ANSWERED,
  FAILED;

  private static final Map<DeliveryStatus, Set<DeliveryStatus>> NEXT =
      Map.of(
          RECEIVED, EnumSet.of(IGNORED, OFFERED, WORKING, ANSWERED, FAILED),
          OFFERED, EnumSet.of(IGNORED, WORKING),
          WORKING, EnumSet.of(IGNORED, WORKING, ANSWERED, FAILED),
          IGNORED, Set.of(),
          ANSWERED, Set.of(),
          FAILED, Set.of());

  public static Set<DeliveryStatus> unfinished() {
    return EnumSet.of(RECEIVED, WORKING);
  }

  public boolean canBecome(DeliveryStatus next) {
    return NEXT.get(this).contains(next);
  }

  public Set<DeliveryStatus> previous() {
    return Arrays.stream(values())
        .filter(status -> status.canBecome(this))
        .collect(Collectors.toUnmodifiableSet());
  }
}
