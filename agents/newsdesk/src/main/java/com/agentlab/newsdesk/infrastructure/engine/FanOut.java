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
    var failure = new AtomicReference<RuntimeException>();
    var started = calls.stream().map(call -> start(call, context, failure)).toList();
    var results = started.stream().map(CompletableFuture::join).toList();
    if (failure.get() != null) {
      throw failure.get();
    }
    return results.stream().flatMap(Optional::stream).toList();
  }

  private <T> CompletableFuture<Optional<T>> start(
      Supplier<T> call, ContextSnapshot context, AtomicReference<RuntimeException> failure) {
    return CompletableFuture.supplyAsync(
        () -> {
          if (failure.get() != null) {
            return Optional.empty();
          }
          try (var scope = context.setThreadLocals()) {
            return Optional.of(call.get());
          } catch (RuntimeException failed) {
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
