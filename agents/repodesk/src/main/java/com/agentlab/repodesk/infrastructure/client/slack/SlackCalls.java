package com.agentlab.repodesk.infrastructure.client.slack;

import com.agentlab.repodesk.application.config.SlackProperties;
import com.agentlab.repodesk.domain.exceptions.SlackClientException;
import com.agentlab.repodesk.domain.exceptions.SlackServerException;

import com.slack.api.methods.SlackApiException;
import com.slack.api.methods.SlackApiTextResponse;
import lombok.RequiredArgsConstructor;
import okhttp3.Response;

import java.io.IOException;
import java.time.Duration;
import java.util.Objects;
import java.util.Set;

import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
class SlackCalls {

  private static final int RETRIES = 2;
  private static final Duration LONGEST_WAIT = Duration.ofSeconds(30);
  private static final int TOO_MANY_REQUESTS = 429;
  private static final int SERVER_ERROR = 500;
  private static final Set<String> PASSING_ERRORS =
      Set.of("internal_error", "fatal_error", "service_unavailable", "ratelimited", "rate_limited");

  private final SlackProperties properties;

  @FunctionalInterface
  interface Call<T extends SlackApiTextResponse> {
    T send() throws IOException, SlackApiException;
  }

  <T extends SlackApiTextResponse> T retried(String method, String harmless, Call<T> call) {
    for (var retry = 0; ; retry++) {
      try {
        return once(method, harmless, call);
      } catch (SlackServerException failure) {
        waitFor(failure, retry);
      }
    }
  }

  void untilDone(Runnable first, Runnable again) {
    for (var retry = 0; ; retry++) {
      try {
        (retry == 0 ? first : again).run();
        return;
      } catch (SlackServerException failure) {
        waitFor(failure, retry);
      }
    }
  }

  <T extends SlackApiTextResponse> T once(String method, String harmless, Call<T> call) {
    try {
      var response = call.send();
      var error = Objects.requireNonNullElse(response.getError(), "");
      if (response.isOk() || (!error.isEmpty() && error.equals(harmless))) {
        return response;
      }
      throw PASSING_ERRORS.contains(error)
          ? SlackServerException.of(method, error, null)
          : SlackClientException.refused(method, error);
    } catch (SlackApiException failure) {
      var response = failure.getResponse();
      if (response.code() == TOO_MANY_REQUESTS) {
        throw SlackServerException.of(method, "HTTP 429", retryAfter(response));
      }
      if (response.code() < SERVER_ERROR) {
        throw SlackClientException.refused(method, "HTTP " + response.code());
      }
      throw SlackServerException.of(method, "HTTP " + response.code(), null);
    } catch (IOException failure) {
      throw SlackServerException.of(method, failure);
    }
  }

  private static @Nullable Duration retryAfter(Response response) {
    var seconds = response.header("Retry-After", "");
    return seconds.matches("\\d{1,6}") ? Duration.ofSeconds(Long.parseLong(seconds)) : null;
  }

  private void waitFor(SlackServerException failure, int retry) {
    var wait =
        Objects.requireNonNullElseGet(
            failure.getRetryAfter(), () -> properties.callRetryDelay().multipliedBy(1L << retry));
    if (retry == RETRIES || wait.compareTo(LONGEST_WAIT) > 0) {
      throw failure;
    }
    try {
      Thread.sleep(wait);
    } catch (InterruptedException interrupted) {
      Thread.currentThread().interrupt();
      throw failure;
    }
  }
}
