package com.agentlab.newsdesk.test.model;

import lombok.SneakyThrows;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Function;

import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.prompt.ChatOptions;
import org.springframework.ai.chat.prompt.Prompt;

public final class OverlappingModel implements ChatModel {

  private static final int HELD_MILLIS = 100;

  private final Function<Prompt, ChatResponse> replies;
  private final CountDownLatch tooMany;
  private final AtomicInteger inFlight = new AtomicInteger();
  private final AtomicInteger peak = new AtomicInteger();
  private final AtomicInteger calls = new AtomicInteger();

  public OverlappingModel(int allowed, ChatResponse reply) {
    this(allowed, prompt -> reply);
  }

  public OverlappingModel(int allowed, Function<Prompt, ChatResponse> replies) {
    this.tooMany = new CountDownLatch(allowed + 1);
    this.replies = replies;
  }

  @Override
  @SneakyThrows(InterruptedException.class)
  public ChatResponse call(Prompt prompt) {
    calls.incrementAndGet();
    peak.accumulateAndGet(inFlight.incrementAndGet(), Math::max);
    tooMany.countDown();
    tooMany.await(HELD_MILLIS, TimeUnit.MILLISECONDS);
    inFlight.decrementAndGet();
    return replies.apply(prompt);
  }

  @Override
  public ChatOptions getOptions() {
    return ChatOptions.builder().build();
  }

  public int peak() {
    return peak.get();
  }

  public int calls() {
    return calls.get();
  }
}
