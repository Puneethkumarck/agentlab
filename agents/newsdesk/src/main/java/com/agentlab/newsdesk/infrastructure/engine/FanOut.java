package com.agentlab.newsdesk.infrastructure.engine;

import com.agentlab.newsdesk.application.config.CallProperties;

import io.micrometer.context.ContextSnapshot;
import io.micrometer.context.ContextSnapshotFactory;

import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Supplier;

import org.springframework.stereotype.Component;
import org.springframework.util.ReflectionUtils;

@Component
public class FanOut implements AutoCloseable {

  private final ContextSnapshotFactory contexts = ContextSnapshotFactory.builder().build();
  private final ExecutorService pool;

  public FanOut(CallProperties calls) {
    this.pool =
        Executors.newFixedThreadPool(
            calls.maxConcurrent(), Thread.ofVirtual().name("model-call-", 0).factory());
  }

  <T> List<T> all(List<Supplier<T>> calls) {
    var context = contexts.captureAll();
    var failure = new AtomicReference<Throwable>();
    var started = calls.stream().map(call -> start(call, context, failure)).toList();
    var results = started.stream().map(CompletableFuture::join).toList();
    if (failure.get() != null) {
      ReflectionUtils.rethrowRuntimeException(failure.get());
    }
    return results.stream().flatMap(Optional::stream).toList();
  }

  private <T> CompletableFuture<Optional<T>> start(
      Supplier<T> call, ContextSnapshot context, AtomicReference<Throwable> failure) {
    return CompletableFuture.supplyAsync(
        () -> {
          if (failure.get() != null) {
            return Optional.empty();
          }
          try (var scope = context.setThreadLocals()) {
            return Optional.of(call.get());
          } catch (RuntimeException | Error failed) {
            failure.compareAndSet(null, failed);
            return Optional.empty();
          }
        },
        pool);
  }

  @Override
  public void close() {
    pool.close();
  }
}
