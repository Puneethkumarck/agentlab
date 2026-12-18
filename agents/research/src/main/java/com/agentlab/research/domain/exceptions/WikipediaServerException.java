package com.agentlab.research.domain.exceptions;

import java.time.Duration;
import java.util.Optional;

import org.jspecify.annotations.Nullable;

public class WikipediaServerException extends InternalException {

  private final boolean rateLimited;
  private final @Nullable Duration retryAfter;

  private WikipediaServerException(
      String request, boolean rateLimited, @Nullable Duration retryAfter, Throwable cause) {
    super("Wikipedia is unavailable for the %s request".formatted(request), cause);
    this.rateLimited = rateLimited;
    this.retryAfter = retryAfter;
  }

  public static WikipediaServerException of(String request, Throwable cause) {
    return new WikipediaServerException(request, false, null, cause);
  }

  public static WikipediaServerException rateLimited(
      String request, @Nullable Duration retryAfter, Throwable cause) {
    return new WikipediaServerException(request, true, retryAfter, cause);
  }

  public boolean rateLimited() {
    return rateLimited;
  }

  public Optional<Duration> retryAfter() {
    return Optional.ofNullable(retryAfter);
  }
}
