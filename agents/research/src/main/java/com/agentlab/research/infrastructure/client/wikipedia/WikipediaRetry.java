package com.agentlab.research.infrastructure.client.wikipedia;

import com.agentlab.research.domain.exceptions.WikipediaServerException;

import lombok.extern.slf4j.Slf4j;

import java.time.Duration;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Supplier;

import org.jspecify.annotations.Nullable;
import org.springframework.core.retry.RetryPolicy;
import org.springframework.core.retry.RetryTemplate;
import org.springframework.util.backoff.BackOff;
import org.springframework.util.backoff.BackOffExecution;

@Slf4j
final class WikipediaRetry {

  private static final int MAX_RETRIES = 2;
  private static final long SERVER_ERROR_DELAY_MS = 200;
  private static final long SERVER_ERROR_MAX_DELAY_MS = 2000;
  private static final long MAX_JITTER_MS = 100;
  private static final Duration LONGEST_SERVER_ERROR_BACKOFF =
      Duration.ofMillis((SERVER_ERROR_DELAY_MS << (MAX_RETRIES - 1)) + MAX_JITTER_MS);

  private final Duration rateLimitDelay;
  private final Duration rateLimitMaxWait;

  WikipediaRetry(Duration rateLimitDelay, Duration rateLimitMaxWait) {
    if (rateLimitDelay.compareTo(LONGEST_SERVER_ERROR_BACKOFF) <= 0) {
      throw new IllegalArgumentException(
          ("application.clients.wikipedia.rate-limit-delay must be longer than %d ms, the longest"
                  + " back-off after a 5xx")
              .formatted(LONGEST_SERVER_ERROR_BACKOFF.toMillis()));
    }
    this.rateLimitDelay = rateLimitDelay;
    this.rateLimitMaxWait = rateLimitMaxWait;
  }

  <T> T call(Supplier<T> request) {
    return new RetryTemplate(new CallPolicy()).invoke(request);
  }

  private final class CallPolicy implements RetryPolicy {

    private @Nullable WikipediaServerException lastFailure;

    @Override
    public boolean shouldRetry(Throwable failure) {
      if (!(failure instanceof WikipediaServerException serverFailure)) {
        return false;
      }
      lastFailure = serverFailure;
      var tooLong = serverFailure.retryAfter().filter(wait -> wait.compareTo(rateLimitMaxWait) > 0);
      if (tooLong.isPresent()) {
        log.warn(
            "Wikipedia asked to wait {} s, over the {} maximum: not retrying",
            tooLong.get().toSeconds(),
            rateLimitMaxWait);
        return false;
      }
      return true;
    }

    @Override
    public BackOff getBackOff() {
      return () -> new CallBackOff();
    }

    private final class CallBackOff implements BackOffExecution {

      private int retries;

      @Override
      public long nextBackOff() {
        if (retries >= MAX_RETRIES || lastFailure == null) {
          return STOP;
        }
        var wait = waitMillis(lastFailure, retries);
        retries++;
        return wait + ThreadLocalRandom.current().nextLong(MAX_JITTER_MS + 1);
      }
    }
  }

  long waitMillis(WikipediaServerException failure, int retry) {
    if (!failure.rateLimited()) {
      return Math.min(SERVER_ERROR_DELAY_MS << retry, SERVER_ERROR_MAX_DELAY_MS);
    }
    var fallback = rateLimitDelay.multipliedBy(1L << retry);
    var capped = fallback.compareTo(rateLimitMaxWait) > 0 ? rateLimitMaxWait : fallback;
    return failure.retryAfter().orElse(capped).toMillis();
  }
}
