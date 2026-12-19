package com.agentlab.repodesk.test.config;

import lombok.RequiredArgsConstructor;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.concurrent.atomic.AtomicReference;

@RequiredArgsConstructor
public final class MovableClock extends Clock {

  private final Instant start;
  private final AtomicReference<Duration> passed = new AtomicReference<>(Duration.ZERO);

  public void advance(Duration duration) {
    passed.accumulateAndGet(duration, Duration::plus);
  }

  public void reset() {
    passed.set(Duration.ZERO);
  }

  @Override
  public Instant instant() {
    return start.plus(passed.get());
  }

  @Override
  public ZoneId getZone() {
    return ZoneOffset.UTC;
  }

  @Override
  public Clock withZone(ZoneId zone) {
    return Clock.fixed(instant(), zone);
  }
}
