package com.agentlab.platform.eval.test.support;

import com.agentlab.platform.eval.PrimaryModel;

import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import lombok.RequiredArgsConstructor;

import java.time.Duration;
import java.util.concurrent.locks.LockSupport;

@RequiredArgsConstructor
public final class CircuitPrimaryModel implements PrimaryModel {

  private static final Duration LONGEST_PAUSE = Duration.ofSeconds(1);

  private final CircuitBreaker breaker;

  @Override
  public boolean awaitCallPermitted(Duration maxWait) {
    var deadline = System.nanoTime() + maxWait.toNanos();
    while (!breaker.tryAcquirePermission()) {
      var left = deadline - System.nanoTime();
      if (left <= 0 || Thread.currentThread().isInterrupted()) {
        return false;
      }
      LockSupport.parkNanos(Math.min(left, LONGEST_PAUSE.toNanos()));
    }
    breaker.releasePermission();
    return true;
  }
}
