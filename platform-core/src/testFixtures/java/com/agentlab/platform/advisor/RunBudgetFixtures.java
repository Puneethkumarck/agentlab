package com.agentlab.platform.advisor;

import static com.agentlab.platform.advisor.ChatClientFixtures.ask;
import static lombok.AccessLevel.PRIVATE;

import com.agentlab.platform.run.RunContext;

import lombok.NoArgsConstructor;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

import org.springframework.ai.chat.metadata.ChatResponseMetadata;
import org.springframework.ai.chat.metadata.DefaultUsage;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.prompt.ChatOptions;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.model.tool.ToolCallingChatOptions;

@NoArgsConstructor(access = PRIVATE)
public final class RunBudgetFixtures {

  public static ChatResponse withUsage(ChatResponse response, int input, int output) {
    return new ChatResponse(
        response.getResults(),
        ChatResponseMetadata.builder().usage(new DefaultUsage(input, output)).build());
  }

  public static void askInParallel(int callers, HeldModel model, RunContext run) {
    try (var pool = Executors.newVirtualThreadPerTaskExecutor()) {
      for (var caller = 0; caller < callers; caller++) {
        pool.execute(() -> {
          ask(model, run, List.of(), Map.of(), new RunBudgetAdvisor());
          model.callerReturned();
        });
      }
    }
  }

  public static final class HeldModel implements ChatModel {

    private final AtomicInteger calls = new AtomicInteger();
    private final CountDownLatch returns;
    private final ChatResponse reply;

    public HeldModel(int untilReturned, ChatResponse reply) {
      this.returns = new CountDownLatch(untilReturned);
      this.reply = reply;
    }

    @Override
    public ChatResponse call(Prompt prompt) {
      calls.incrementAndGet();
      try {
        returns.await(2, TimeUnit.SECONDS);
      } catch (InterruptedException interrupted) {
        Thread.currentThread().interrupt();
      }
      return reply;
    }

    @Override
    public ChatOptions getOptions() {
      return ToolCallingChatOptions.builder().build();
    }

    public int calls() {
      return calls.get();
    }

    void callerReturned() {
      returns.countDown();
    }
  }

  public static final class SlowModel implements ChatModel {

    private final AtomicLong nanos;
    private final ChatResponse reply;

    public SlowModel(AtomicLong nanos, ChatResponse reply) {
      this.nanos = nanos;
      this.reply = reply;
    }

    @Override
    public ChatResponse call(Prompt prompt) {
      nanos.addAndGet(Duration.ofMillis(1_500).toNanos());
      return reply;
    }

    @Override
    public ChatOptions getOptions() {
      return ToolCallingChatOptions.builder().build();
    }
  }
}
