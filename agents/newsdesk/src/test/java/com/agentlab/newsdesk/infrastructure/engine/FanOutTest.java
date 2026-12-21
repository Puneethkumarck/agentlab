package com.agentlab.newsdesk.infrastructure.engine;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;

import com.agentlab.newsdesk.application.config.CallProperties;

import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;

class FanOutTest {

  @Test
  void shouldReturnTheResultsInTheOrderOfTheCalls() {
    // given
    var lastIsDone = new CompletableFuture<Void>();
    Supplier<Integer> first =
        () -> {
          lastIsDone.join();
          return 1;
        };
    Supplier<Integer> last =
        () -> {
          lastIsDone.complete(null);
          return 2;
        };

    try (var fanOut = new FanOut(new CallProperties(2))) {
      // when
      var results = fanOut.all(List.of(first, last));

      // then
      assertThat(results).containsExactly(1, 2);
    }
  }

  @Test
  void shouldThrowTheFailureItselfOnceTheCallsInFlightAreDone() {
    // given
    var finished = new CopyOnWriteArrayList<Integer>();
    var otherStarted = new CompletableFuture<Void>();
    var hasFailed = new CompletableFuture<Void>();
    var failure = new IllegalStateException("the model is down");
    Supplier<Integer> failing =
        () -> {
          otherStarted.join();
          hasFailed.complete(null);
          throw failure;
        };
    Supplier<Integer> inFlight =
        () -> {
          otherStarted.complete(null);
          hasFailed.join();
          new CompletableFuture<Void>().completeOnTimeout(null, 50, TimeUnit.MILLISECONDS).join();
          finished.add(0);
          return 0;
        };
    var queued =
        IntStream.rangeClosed(1, 20)
            .<Supplier<Integer>>mapToObj(number ->
                () -> {
                  finished.add(number);
                  return number;
                });
    var calls = Stream.concat(Stream.of(failing, inFlight), queued).toList();

    try (var fanOut = new FanOut(new CallProperties(2))) {
      // when
      var thrown = catchThrowable(() -> fanOut.all(calls));

      // then
      assertThat(thrown).isSameAs(failure);
      assertThat(finished).containsExactly(0);
    }
  }
}
