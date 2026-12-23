package com.agentlab.platform.slack;

import com.google.gson.JsonObject;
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
import java.util.function.Predicate;
import java.util.function.Supplier;

import org.jspecify.annotations.Nullable;
import org.springframework.core.retry.RetryPolicy;
import org.springframework.core.retry.RetryTemplate;
import org.springframework.util.backoff.BackOff;
import org.springframework.util.backoff.BackOffExecution;

@RequiredArgsConstructor
public class SlackCalls {

  private static final int MAX_RETRIES = 2;
  private static final long MAX_JITTER_MS = 100;
  private static final int TOO_MANY_REQUESTS = 429;
  private static final int SERVER_ERROR = 500;
  private static final Set<String> LIMITS = Set.of("ratelimited", "rate_limited");
  private static final Set<String> PASSING_ERRORS =
      Set.of("internal_error", "fatal_error", "service_unavailable");

  private static final MediaType PNG = MediaType.get("image/png");
  private static final MediaType JSON = MediaType.get("application/json; charset=utf-8");

  private final SlackProperties properties;
  private final Slack slack;

  @FunctionalInterface
  public interface Call<T extends SlackApiTextResponse> {
    T send() throws IOException, SlackApiException;
  }

  public <T extends SlackApiTextResponse> T retried(String method, String harmless, Call<T> call) {
    return retried(() -> once(method, harmless, call));
  }

  public <T> T retried(Supplier<T> call) {
    return new RetryTemplate(new CallPolicy(_ -> true)).invoke(call);
  }

  public <T extends SlackApiTextResponse> T retriedWhenNotTaken(
      String method, String harmless, Call<T> call) {
    return new RetryTemplate(new CallPolicy(SlackUnavailableException::isNotTaken))
        .invoke(() -> once(method, harmless, call));
  }

  public <T extends SlackApiTextResponse> T once(String method, String harmless, Call<T> call) {
    try {
      var response = call.send();
      var error = Objects.requireNonNullElse(response.getError(), "");
      if (response.isOk() || (!error.isEmpty() && error.equals(harmless))) {
        return response;
      }
      if (LIMITS.contains(error)) {
        throw SlackUnavailableException.limited(method, error, null);
      }
      throw PASSING_ERRORS.contains(error)
          ? SlackUnavailableException.failed(method, error)
          : SlackRefusedException.refused(method, error);
    } catch (SlackApiException failure) {
      throw unsuccessful(method, failure.getResponse());
    } catch (IOException failure) {
      throw SlackUnavailableException.unanswered(method, failure);
    }
  }

  public void replyPrivately(SlackCommand command, String text) {
    var body = new JsonObject();
    body.addProperty("response_type", "ephemeral");
    body.addProperty("text", text);
    var reply = RequestBody.create(body.toString(), JSON);
    new RetryTemplate(new CallPolicy(SlackUnavailableException::isNotTaken))
        .invoke(() -> {
          send("the private reply", command.replyAddress(), reply);
          return true;
        });
  }

  public void upload(String address, byte[] png) {
    send("the upload", address, RequestBody.create(png, PNG));
  }

  private void send(String name, String address, RequestBody body) {
    var request = new Request.Builder().url(address).post(body).build();
    try (var response = slack.getHttpClient().getOkHttpClient().newCall(request).execute()) {
      if (!response.isSuccessful()) {
        throw unsuccessful(name, response);
      }
    } catch (IOException failure) {
      throw SlackUnavailableException.unanswered(name, failure);
    }
  }

  private static RuntimeException unsuccessful(String method, Response response) {
    if (response.code() == TOO_MANY_REQUESTS) {
      return SlackUnavailableException.limited(method, "HTTP 429", retryAfter(response));
    }
    return response.code() < SERVER_ERROR
        ? SlackRefusedException.status(method, response.code())
        : SlackUnavailableException.failed(method, "HTTP " + response.code());
  }

  private static @Nullable Duration retryAfter(Response response) {
    var seconds = response.header("Retry-After", "");
    return seconds.matches("\\d{1,6}") ? Duration.ofSeconds(Long.parseLong(seconds)) : null;
  }

  @RequiredArgsConstructor
  private final class CallPolicy implements RetryPolicy {

    private final Predicate<SlackUnavailableException> repeatable;

    private Optional<Duration> asked = Optional.empty();

    @Override
    public boolean shouldRetry(Throwable failure) {
      if (!(failure instanceof SlackUnavailableException unavailable)
          || !repeatable.test(unavailable)) {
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
