package com.agentlab.platform.run;

import java.math.BigDecimal;

public record CacheEffect(BigDecimal savedByReads, BigDecimal extraForWrites) {

  public static final CacheEffect NONE = new CacheEffect(BigDecimal.ZERO, BigDecimal.ZERO);

  public CacheEffect plus(CacheEffect other) {
    return new CacheEffect(
        savedByReads.add(other.savedByReads), extraForWrites.add(other.extraForWrites));
  }
}
