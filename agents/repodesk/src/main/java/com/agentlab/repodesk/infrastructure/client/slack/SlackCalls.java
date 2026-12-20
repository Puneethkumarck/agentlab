package com.agentlab.repodesk.infrastructure.client.slack;

import com.agentlab.repodesk.application.config.SlackProperties;
import com.agentlab.repodesk.domain.exceptions.SlackClientException;
import com.agentlab.repodesk.domain.exceptions.SlackServerException;

import com.slack.api.Slack;
import com.slack.api.methods.SlackApiException;
import com.slack.api.methods.SlackApiTextResponse;
import lombok.RequiredArgsConstructor;
import okhttp3.MediaType;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;

import java.io.IOException;
import java.time.Duration;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Supplier;

import org.jspecify.annotations.Nullable;
import org.springframework.core.retry.RetryPolicy;
import org.springframework.core.retry.RetryTemplate;
import org.springframework.stereotype.Component;
import org.springframework.util.backoff.BackOff;
import org.springframework.util.backoff.BackOffExecution;

@Component
@RequiredArgsConstructor
class SlackCalls {

  private static final int MAX_RETRIES = 2;
  private static final long MAX_JITTER_MS = 100;
  private static final int TOO_MANY_REQUESTS = 429;
  private static final int SERVER_ERROR = 500;
  private static final Set<String> PASSING_ERRORS =
      Set.of("internal_error", "fatal_error", "service_unavailable", "ratelimited", "rate_limited");

  private static final MediaType PNG = MediaType.get("image/png");

  private final SlackProperties properties;
  private final Slack slack;

  @FunctionalInterface
  interface Call<T extends SlackApiTextResponse> {
    T send() throws IOException, SlackApiException;
  }

  <T extends SlackApiTextResponse> T retried(String method, String harmless, Call<T> call) {
    return retried(() -> once(method, harmless, call));
  }

  <T> T retried(Supplier<T> call) {
    return new RetryTemplate(new CallPolicy()).invoke(call);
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
        throw SlackClientException.status(method, response.code());
      }
      throw SlackServerException.of(method, "HTTP " + response.code(), null);
    } catch (IOException failure) {
      throw SlackServerException.of(method, failure);
    }
  }

  void upload(String address, byte[] png) {
    var request = new Request.Builder().url(address).post(RequestBody.create(png, PNG)).build();
    try (var response = slack.getHttpClient().getOkHttpClient().newCall(request).execute()) {
      if (!response.isSuccessful()) {
        throw SlackClientException.status("the upload", response.code());
      }
    } catch (IOException failure) {
      throw SlackServerException.of("the upload", failure);
    }
  }

  private static @Nullable Duration retryAfter(Response response) {
    var seconds = response.header("Retry-After", "");
    return seconds.matches("\\d{1,6}") ? Duration.ofSeconds(Long.parseLong(seconds)) : null;
  }

  private final class CallPolicy implements RetryPolicy {

    private Optional<Duration> asked = Optional.empty();

    @Override
    public boolean shouldRetry(Throwable failure) {
      if (!(failure instanceof SlackServerException unavailable)) {
        return false;
      }
      asked = unavailable.retryAfter();
      return asked.filter(wait -> wait.compareTo(properties.callRetryMaxWait()) > 0).isEmpty();
    }

    @Override
    public BackOff getBackOff() {
      return CallBackOff::new;
    }

    private final class CallBackOff implements BackOffExecution {

      private int retries;

      @Override
      public long nextBackOff() {
        if (retries == MAX_RETRIES) {
          return STOP;
        }
        var delay = properties.callRetryDelay().multipliedBy(1L << retries);
        retries++;
        return asked.orElse(delay).toMillis()
            + ThreadLocalRandom.current().nextLong(MAX_JITTER_MS + 1);
      }
    }
  }
}
