package com.agentlab.platform.run;

import java.math.BigDecimal;

public record ModelPrice(
    BigDecimal input, BigDecimal output, BigDecimal cacheRead, BigDecimal cacheWrite) {

  public static final ModelPrice FREE =
      new ModelPrice(BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO);

  private static final BigDecimal MILLION = BigDecimal.valueOf(1_000_000);

  public ModelPrice {
    if (input.signum() < 0
        || output.signum() < 0
        || cacheRead.signum() < 0
        || cacheWrite.signum() < 0) {
      throw new IllegalArgumentException(
          "prices must not be negative: %s, %s, %s, %s"
              .formatted(input, output, cacheRead, cacheWrite));
    }
  }

  public BigDecimal cost(TokenUsage usage) {
    return input
        .multiply(BigDecimal.valueOf(usage.input()))
        .add(output.multiply(BigDecimal.valueOf(usage.output())))
        .add(cacheRead.multiply(BigDecimal.valueOf(usage.cacheRead())))
        .add(cacheWrite.multiply(BigDecimal.valueOf(usage.cacheWrite())))
        .divide(MILLION);
  }

  public CacheEffect cacheEffect(TokenUsage usage) {
    return new CacheEffect(
        input.subtract(cacheRead).multiply(BigDecimal.valueOf(usage.cacheRead())).divide(MILLION),
        cacheWrite
            .subtract(input)
            .multiply(BigDecimal.valueOf(usage.cacheWrite()))
            .divide(MILLION));
  }
}
